# syntax=docker/dockerfile:1
FROM node:22-alpine AS build
WORKDIR /build/frontend
RUN corepack enable
COPY app/frontend/package.json app/frontend/pnpm-lock.yaml app/frontend/pnpm-workspace.yaml ./
COPY app/frontend/apps/web/package.json ./apps/web/package.json
COPY app/frontend/apps/admin/package.json ./apps/admin/package.json
COPY app/frontend/packages/api-client/package.json ./packages/api-client/package.json
COPY app/frontend/packages/shared/package.json ./packages/shared/package.json
COPY app/frontend/packages/theme/package.json ./packages/theme/package.json
# web 的 postinstall 需要这个脚本；保持安装行为并复用依赖缓存层。
COPY app/frontend/apps/web/scripts/copy-vditor.mjs ./apps/web/scripts/copy-vditor.mjs
RUN pnpm install --frozen-lockfile
COPY app/frontend/ ./
RUN pnpm --filter @jiyu/web build && pnpm --filter @jiyu/admin build

FROM nginx:1.27-alpine
RUN rm /etc/nginx/conf.d/default.conf
COPY deploy/nginx/conf.d/ /etc/nginx/conf.d/
COPY --from=build /build/frontend/apps/web/dist/ /usr/share/nginx/web/
COPY --from=build /build/frontend/apps/admin/dist/ /usr/share/nginx/admin/
EXPOSE 80 8081
