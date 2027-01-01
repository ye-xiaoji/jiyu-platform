#!/usr/bin/env python3
"""将 6 张种子商品封面同步到 MinIO，并维护 media_file / media_reference / product.cover_url。

背景：商品媒体统一走 MinIO + /api/media/{id} 代理（不走公开桶、不走前端静态目录）。
seed-real-products.sql 只负责业务数据；二进制封面由本脚本负责，脚本可重复执行。

用法（在仓库根目录执行）：
    pip install "minio>=7" "psycopg[binary]>=3"
    DB_PASSWORD=<本地库口令> python app/backend/scripts/seed_product_covers.py

环境变量：
    DB_HOST / DB_PORT / DB_NAME / DB_USERNAME（别名 DB_USER）/ DB_PASSWORD
    MINIO_ENDPOINT / MINIO_ACCESS_KEY / MINIO_SECRET_KEY / MINIO_BUCKET
    未设置时使用本地 dev 默认值；部署环境请显式传入。

行为：
    1. 把 seed-media/product-covers/<文件名> 上传到 storage_key=product/seed/<文件名>；
    2. 复用商品当前引用的媒体行（仅替换对象与元数据、把 storage_key 迁到稳定键），
       没有引用时按 storage_key 查找或新建 media_file；
    3. 写入 PRODUCT 类型 media_reference，保证孤儿清理不会误删；
    4. 把商品 cover_url 与 images 更新为 /api/media/{id}。
    商品尚未执行 seed SQL 时，仅准备媒体行，商品关联留给 seed SQL 按 storage_key 回填。
"""

from __future__ import annotations

import io
import os
import re
import struct
import sys
from pathlib import Path
from typing import Optional

import psycopg
from minio import Minio
from minio.error import S3Error

SEED_KEY_PREFIX = "product/seed/"
ASSET_DIR = Path(__file__).resolve().parent / "seed-media" / "product-covers"

# 商品标题必须与 seed-real-products.sql 中的 title 完全一致。
COVERS = [
    ("宇树 G1 人形机器人", "unitree-g1.png"),
    ("智元 D1 Max 四足机器人", "agibot-d1-max.png"),
    ("云深处 山猫 S10 轮足机器人", "deeprobotics-s10.png"),
    ("优必选 Walker C1 人形机器人", "ubtech-walker-c1.png"),
    ("乐聚 KUAVO5 全尺寸人形机器人", "leju-kuavo5.png"),
    ("智元 灵犀 X2 人形机器人", "agibot-x2.png"),
]

MEDIA_URL = re.compile(r"^/api/media/(\d+)$")


def png_size(data: bytes) -> tuple[int, int]:
    if len(data) < 24 or data[:8] != b"\x89PNG\r\n\x1a\n" or data[12:16] != b"IHDR":
        raise ValueError("不是有效的 PNG 文件")
    return struct.unpack(">II", data[16:24])


def env(name: str, default: Optional[str] = None, *aliases: str) -> str:
    for key in (name, *aliases):
        value = os.environ.get(key)
        if value:
            return value
    if default is None:
        raise SystemExit(f"缺少环境变量 {name}")
    return default


def main() -> int:
    db_password = env("DB_PASSWORD")
    db = psycopg.connect(
        host=env("DB_HOST", "127.0.0.1"),
        port=int(env("DB_PORT", "5432")),
        dbname=env("DB_NAME", "jiyu"),
        user=env("DB_USERNAME", "postgres", "DB_USER"),
        password=db_password,
        connect_timeout=5,
    )
    endpoint = env("MINIO_ENDPOINT", "http://127.0.0.1:9000")
    secure = endpoint.lower().startswith("https://")
    storage = Minio(
        endpoint.replace("http://", "").replace("https://", "").rstrip("/"),
        access_key=env("MINIO_ACCESS_KEY", "admin"),
        secret_key=env("MINIO_SECRET_KEY", "admin12345"),
        secure=secure,
    )
    bucket = env("MINIO_BUCKET", "jiyu-media")
    if not storage.bucket_exists(bucket):
        storage.make_bucket(bucket)

    with db.cursor() as cur:
        for title, filename in COVERS:
            path = ASSET_DIR / filename
            data = path.read_bytes()
            width, height = png_size(data)
            key = SEED_KEY_PREFIX + filename

            cur.execute("SELECT id, cover_url FROM product WHERE title = %s", (title,))
            product = cur.fetchone()
            product_id = product[0] if product else None
            referenced_media_id = None
            if product and product[1]:
                match = MEDIA_URL.match(product[1])
                if match:
                    referenced_media_id = int(match.group(1))

            media_id: Optional[int] = None
            old_key: Optional[str] = None
            current: Optional[tuple] = None

            # 优先复用商品当前引用的有效媒体行，地址 /api/media/{id} 保持不变。
            if referenced_media_id is not None:
                cur.execute(
                    """
                    SELECT id, storage_key, original_name, mime_type, size_bytes, width, height, deleted_at
                    FROM media_file WHERE id = %s AND deleted_at IS NULL
                    """,
                    (referenced_media_id,),
                )
                current = cur.fetchone()
            if current is None:
                cur.execute(
                    """
                    SELECT id, storage_key, original_name, mime_type, size_bytes, width, height, deleted_at
                    FROM media_file WHERE storage_key = %s
                    """,
                    (key,),
                )
                current = cur.fetchone()
            if current is not None:
                media_id, old_key = current[0], current[1]

            storage.put_object(
                bucket,
                key,
                data=io.BytesIO(data),
                length=len(data),
                content_type="image/png",
            )
            if media_id is None:
                cur.execute(
                    """
                    INSERT INTO media_file (owner_id, media_type, storage_key, original_name,
                                            mime_type, size_bytes, width, height)
                    VALUES (NULL, 'IMAGE', %s, %s, 'image/png', %s, %s, %s)
                    RETURNING id
                    """,
                    (key, filename, len(data), width, height),
                )
                media_id = cur.fetchone()[0]
            elif current[7] is not None or current[1:7] != (key, filename, "image/png", len(data), width, height):
                cur.execute(
                    """
                    UPDATE media_file
                    SET storage_key = %s, original_name = %s, mime_type = 'image/png',
                        size_bytes = %s, width = %s, height = %s,
                        version = version + 1, updated_at = CURRENT_TIMESTAMP, deleted_at = NULL
                    WHERE id = %s
                    """,
                    (key, filename, len(data), width, height, media_id),
                )

            url = f"/api/media/{media_id}"
            if product_id is not None:
                cur.execute(
                    "DELETE FROM media_reference WHERE target_type = 'PRODUCT' AND target_id = %s AND media_id <> %s",
                    (product_id, media_id),
                )
                cur.execute(
                    """
                    INSERT INTO media_reference (media_id, target_type, target_id)
                    VALUES (%s, 'PRODUCT', %s)
                    ON CONFLICT (media_id, target_type, target_id) DO NOTHING
                    """,
                    (media_id, product_id),
                )
                cur.execute(
                    """
                    UPDATE product
                    SET cover_url = %s, images = jsonb_build_array(%s::text),
                        version = version + 1, updated_at = CURRENT_TIMESTAMP
                    WHERE id = %s
                      AND (cover_url IS DISTINCT FROM %s
                           OR images IS DISTINCT FROM jsonb_build_array(%s::text))
                    """,
                    (url, url, product_id, url, url),
                )

            db.commit()

            # 提交后再删旧对象，避免事务回滚时丢原文件。
            if old_key and old_key != key:
                cur.execute("SELECT COUNT(*) FROM media_file WHERE storage_key = %s", (old_key,))
                if cur.fetchone()[0] == 0:
                    try:
                        storage.remove_object(bucket, old_key)
                    except S3Error as exc:
                        print(f"WARN 旧对象清理失败 {old_key}: {exc}", file=sys.stderr)

            if product_id is None:
                print(f"OK  media={media_id} {title} -> {url}（商品尚未创建，待 seed SQL 回填）")
            else:
                print(f"OK  media={media_id} {title} -> {url}")

    db.close()
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
