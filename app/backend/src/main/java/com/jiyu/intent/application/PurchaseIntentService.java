package com.jiyu.intent.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jiyu.common.error.BizException;
import com.jiyu.common.error.ErrorCode;
import com.jiyu.common.web.PageQuery;
import com.jiyu.common.web.PageResult;
import com.jiyu.intent.domain.PurchaseIntentStatus;
import com.jiyu.intent.infrastructure.persistence.PurchaseIntentDO;
import com.jiyu.intent.infrastructure.persistence.PurchaseIntentMapper;
import com.jiyu.intent.infrastructure.persistence.PurchaseIntentPageRow;
import com.jiyu.intent.web.PurchaseIntentDtos;
import com.jiyu.product.domain.ProductStatus;
import com.jiyu.product.domain.SkuStatus;
import com.jiyu.product.infrastructure.persistence.ProductMapper;
import com.jiyu.product.infrastructure.persistence.ProductSkuMapper;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 购买意愿用例；线索独立于订单，不创建订单、不扣库存、不改销量。
 */
@Service
@RequiredArgsConstructor
public class PurchaseIntentService {
    private final PurchaseIntentMapper purchaseIntentMapper;
    private final ProductMapper productMapper;
    private final ProductSkuMapper productSkuMapper;

    /**
     * 创建或复用当前用户同商品同类型的待处理意向，唯一索引覆盖并发重复提交。
     */
    @Transactional
    public PurchaseIntentDtos.UserView create(Long userId, PurchaseIntentDtos.CreateRequest request) {
        ensureProductAndSku(request.productId(), request.skuId());
        String message = request.message();
        String contact = normalizeContact(request.contact());
        PurchaseIntentDO existing = findPending(userId, request.productId(), request.type());
        if (existing != null)
            return resolveDuplicate(existing, userId, request.skuId(), message, contact);

        int inserted = purchaseIntentMapper.insertPending(userId, request.productId(), request.skuId(), request.type(),
                message, contact);
        PurchaseIntentDO intent = inserted == 1 ? findPending(userId, request.productId(), request.type()) : null;
        if (intent == null)
            intent = findPending(userId, request.productId(), request.type());
        if (intent == null)
            throw new BizException(ErrorCode.INTERNAL_ERROR);
        return resolveDuplicate(intent, userId, request.skuId(), message, contact);
    }

    @Transactional(readOnly = true)
    public PageResult<PurchaseIntentDtos.UserView> listMine(Long userId, PageQuery query) {
        IPage<PurchaseIntentPageRow> page = purchaseIntentMapper.selectUserPage(new Page<>(query.page(), query.size()),
                userId);
        return new PageResult<>(page.getRecords().stream().map(this::toUserView).toList(), page.getCurrent(),
                page.getSize(), page.getTotal());
    }

    /**
     * 仅待处理意向可撤回；重复撤回返回已撤回记录，其他状态不允许逆向改变。
     */
    @Transactional
    public PurchaseIntentDtos.UserView cancel(Long userId, Long id) {
        PurchaseIntentDO intent = requireMine(id, userId);
        if (intent.getStatus() == PurchaseIntentStatus.CANCELED) {
            return toUserView(requireUserRow(intent.getId(), userId));
        }
        if (intent.getStatus() != PurchaseIntentStatus.PENDING) {
            throw new BizException(ErrorCode.PURCHASE_INTENT_STATE_INVALID);
        }
        if (purchaseIntentMapper.cancelByUser(id, userId) != 1) {
            PurchaseIntentDO latest = requireMine(id, userId);
            if (latest.getStatus() != PurchaseIntentStatus.CANCELED) {
                throw new BizException(ErrorCode.PURCHASE_INTENT_STATE_INVALID);
            }
        }
        return toUserView(requireUserRow(id, userId));
    }

    @Transactional(readOnly = true)
    public PageResult<PurchaseIntentDtos.AdminView> adminList(PageQuery query, PurchaseIntentStatus status,
            com.jiyu.intent.domain.PurchaseIntentType type, Long productId) {
        IPage<PurchaseIntentPageRow> page = purchaseIntentMapper.selectAdminPage(new Page<>(query.page(), query.size()),
                status, type, productId);
        return new PageResult<>(page.getRecords().stream().map(this::toAdminView).toList(), page.getCurrent(),
                page.getSize(), page.getTotal());
    }

    /**
     * 后台只允许按状态机正向推进，重复设置相同状态保持幂等。
     */
    @Transactional
    public PurchaseIntentDtos.AdminView updateStatus(Long id, PurchaseIntentStatus next) {
        PurchaseIntentPageRow current = requireAdminRow(id);
        if (current.status() == next)
            return toAdminView(current);
        if (!validTransition(current.status(), next)) {
            throw new BizException(ErrorCode.PURCHASE_INTENT_STATE_INVALID);
        }
        purchaseIntentMapper.updateStatus(id, next);
        return toAdminView(requireAdminRow(id));
    }

    private boolean validTransition(PurchaseIntentStatus current, PurchaseIntentStatus next) {
        return (current == PurchaseIntentStatus.PENDING && next == PurchaseIntentStatus.CONTACTED)
                || (current == PurchaseIntentStatus.CONTACTED && next == PurchaseIntentStatus.CLOSED);
    }

    private void ensureProductAndSku(Long productId, Long skuId) {
        var product = productMapper.selectById(productId);
        if (product == null || !ProductStatus.ON_SALE.name().equals(product.getStatus())) {
            throw new BizException(ErrorCode.PRODUCT_NOT_FOUND);
        }
        if (skuId != null) {
            var sku = productSkuMapper.selectById(skuId);
            if (sku == null || !productId.equals(sku.getProductId())
                    || !SkuStatus.ENABLED.name().equals(sku.getStatus())) {
                throw new BizException(ErrorCode.SKU_UNAVAILABLE);
            }
        }
    }

    private String normalizeContact(String contact) {
        return contact == null || contact.isBlank() ? null : contact.trim();
    }

    private PurchaseIntentDtos.UserView resolveDuplicate(PurchaseIntentDO existing, Long userId, Long skuId,
            String message, String contact) {
        if (!Objects.equals(existing.getSkuId(), skuId) || !Objects.equals(existing.getMessage(), message)
                || !Objects.equals(existing.getContact(), contact)) {
            throw new BizException(ErrorCode.PURCHASE_INTENT_DUPLICATED);
        }
        return toUserView(requireUserRow(existing.getId(), userId));
    }

    private PurchaseIntentDO findPending(Long userId, Long productId, com.jiyu.intent.domain.PurchaseIntentType type) {
        return purchaseIntentMapper
                .selectOne(new LambdaQueryWrapper<PurchaseIntentDO>().eq(PurchaseIntentDO::getUserId, userId)
                        .eq(PurchaseIntentDO::getProductId, productId).eq(PurchaseIntentDO::getType, type)
                        .eq(PurchaseIntentDO::getStatus, PurchaseIntentStatus.PENDING).last("LIMIT 1"));
    }

    private PurchaseIntentDO requireMine(Long id, Long userId) {
        PurchaseIntentDO intent = purchaseIntentMapper.selectOne(new LambdaQueryWrapper<PurchaseIntentDO>()
                .eq(PurchaseIntentDO::getId, id).eq(PurchaseIntentDO::getUserId, userId));
        if (intent == null)
            throw new BizException(ErrorCode.CONTENT_NOT_FOUND);
        return intent;
    }

    private PurchaseIntentPageRow requireAdminRow(Long id) {
        PurchaseIntentPageRow row = purchaseIntentMapper.selectAdminById(id);
        if (row == null)
            throw new BizException(ErrorCode.CONTENT_NOT_FOUND);
        return row;
    }

    private PurchaseIntentPageRow requireUserRow(Long id, Long userId) {
        PurchaseIntentPageRow row = purchaseIntentMapper.selectUserById(id, userId);
        if (row == null)
            throw new BizException(ErrorCode.CONTENT_NOT_FOUND);
        return row;
    }

    private PurchaseIntentDtos.UserView toUserView(PurchaseIntentPageRow row) {
        return new PurchaseIntentDtos.UserView(row.id(), row.productId(), row.productTitle(), row.skuId(), row.type(),
                row.message(), row.contact(), row.status(), row.version(), row.createdAt(), row.updatedAt());
    }

    private PurchaseIntentDtos.AdminView toAdminView(PurchaseIntentPageRow row) {
        return new PurchaseIntentDtos.AdminView(row.id(), row.userId(), row.username(), row.nickname(), row.email(),
                row.productId(), row.productTitle(), row.skuId(), row.type(), row.message(), row.contact(),
                row.status(), row.version(), row.createdAt(), row.updatedAt());
    }
}
