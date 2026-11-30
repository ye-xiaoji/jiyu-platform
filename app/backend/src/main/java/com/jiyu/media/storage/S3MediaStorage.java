package com.jiyu.media.storage;

import com.jiyu.media.config.MediaProperties;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.StatObjectArgs;
import io.minio.errors.ErrorResponseException;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** S3 兼容的流式媒体存储；启动确认桶可用，不设置公开访问策略。 */
@Component
@ConditionalOnProperty(prefix = "jiyu.media", name = "storage", havingValue = "s3")
public class S3MediaStorage implements MediaStorage {
    private final MinioClient client;
    private final String bucket;

    public S3MediaStorage(MediaProperties properties) {
        try {
            client = MinioClient.builder().endpoint(properties.getS3Endpoint())
                    .credentials(properties.getS3AccessKey(), properties.getS3SecretKey())
                    .region(properties.getS3Region()).build();
            bucket = properties.getS3Bucket();
            if (!client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
                client.makeBucket(MakeBucketArgs.builder().bucket(bucket).region(properties.getS3Region()).build());
            }
        } catch (Exception ex) {
            // 不附带 SDK 请求上下文，防止配置凭据随异常链进入日志。
            throw new IllegalStateException("S3 媒体桶初始化失败", failure("初始化"));
        }
    }

    @Override
    public Path createTemp() throws IOException {
        return Files.createTempFile("jiyu-media-upload-", ".tmp");
    }

    @Override
    public void save(Path temp, String storageKey, String contentType) throws IOException {
        long size = Files.size(temp);
        try (InputStream input = Files.newInputStream(temp)) {
            client.putObject(PutObjectArgs.builder().bucket(bucket).object(storageKey)
                    .stream(input, size, -1).contentType(contentType).build());
        } catch (Exception ex) {
            throw failure("写入");
        }
        // 与本地 move 一致：成功保存后消费临时文件，调用方随后不再持有该路径。
        Files.delete(temp);
    }

    @Override
    public InputStream open(String storageKey, long offset, long length) throws IOException {
        try {
            GetObjectArgs.Builder args = GetObjectArgs.builder().bucket(bucket).object(storageKey).offset(offset);
            if (length > 0)
                args.length(length);
            return client.getObject(args.build());
        } catch (Exception ex) {
            throw failure("读取");
        }
    }

    @Override
    public long size(String storageKey) throws IOException {
        try {
            return client.statObject(StatObjectArgs.builder().bucket(bucket).object(storageKey).build()).size();
        } catch (Exception ex) {
            throw failure("查询大小");
        }
    }

    @Override
    public void delete(String storageKey) throws IOException {
        try {
            client.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(storageKey).build());
        } catch (Exception ex) {
            throw failure("删除");
        }
    }

    @Override
    public boolean exists(String storageKey) {
        try {
            client.statObject(StatObjectArgs.builder().bucket(bucket).object(storageKey).build());
            return true;
        } catch (ErrorResponseException ex) {
            if (ex.response().code() == 404 || "NoSuchKey".equals(ex.errorResponse().code()))
                return false;
            throw new UncheckedIOException(failure("检查存在性"));
        } catch (Exception ex) {
            // 接口不声明受检异常；故障仍须抛出，不能将鉴权或网络失败当成文件不存在。
            throw new UncheckedIOException(failure("检查存在性"));
        }
    }

    private static IOException failure(String operation) {
        return new IOException("S3 媒体存储" + operation + "失败");
    }
}
