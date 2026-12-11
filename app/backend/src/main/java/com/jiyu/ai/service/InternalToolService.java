package com.jiyu.ai.service;

import com.jiyu.ai.dto.InternalToolDtos;
import com.jiyu.admin.dto.AdminOverviewDtos;
import com.jiyu.admin.service.AdminOverviewService;
import com.jiyu.common.error.BizException;
import com.jiyu.common.error.ErrorCode;
import com.jiyu.user.enums.UserRole;
import com.jiyu.user.service.UserAccountService;
import com.jiyu.ai.mapper.AiKnowledgeMapper;
import com.jiyu.ai.projection.ArticleSearchRow;
import com.jiyu.cart.dto.CartDtos;
import com.jiyu.cart.service.CartService;
import com.jiyu.common.web.PageResult;
import com.jiyu.common.web.PageQuery;
import com.jiyu.order.service.OrderService;
import com.jiyu.product.dto.AdminProductDtos;
import com.jiyu.product.dto.ProductDtos;
import com.jiyu.product.dto.ProductQuery;
import com.jiyu.product.enums.SkuStatus;
import com.jiyu.product.enums.StockLevel;
import com.jiyu.product.service.AdminProductService;
import com.jiyu.product.service.ProductQueryService;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 内部只读工具的业务编排：把现有域服务裁剪成 Python AI 服务可消费的最小事实集。
 *
 * <p>只读是硬约束：本类不写入任何业务表，也不接受调用方传入的用户身份（用户来自签名上下文）。
 * 库存一律只输出档位，不返回具体数量；金额单位统一为分。
 */
@Service
@RequiredArgsConstructor
public class InternalToolService {
    private static final int MAX_PRODUCTS = 5;
    private static final int MAX_ARTICLES = 3;

    private final ProductQueryService productQueryService;
    private final AdminProductService adminProductService;
    private final CartService cartService;
    private final OrderService orderService;
    private final AiKnowledgeMapper knowledgeMapper;
    private final UserAccountService userAccountService;
    private final AdminOverviewService adminOverviewService;

    /** 管理端只读计数仅向当前仍具有管理员角色的用户开放，不返回个人信息或聊天正文。 */
    public AdminOverviewDtos.Overview adminOverview(Long userId) {
        var user = userAccountService.findById(userId);
        if (user == null || user.getRole() != UserRole.ADMIN) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        return adminOverviewService.getOverview();
    }

    /** 按关键词、分类与价格区间召回上架商品候选；条数上限 5。 */
    public InternalToolDtos.ProductSearchResult searchProducts(InternalToolDtos.ProductSearchRequest request) {
        int limit = clamp(request.limit(), MAX_PRODUCTS);
        ProductQuery query = new ProductQuery(1, limit, request.categoryId(), null, null, blankToNull(request.query()),
                request.minPriceCents(), request.maxPriceCents(), null, "default");
        PageResult<ProductDtos.ProductListView> page = productQueryService.page(query, null);
        List<InternalToolDtos.ProductItem> items = page.items().stream()
                .map(item -> new InternalToolDtos.ProductItem(item.id(), item.title(), item.brand(),
                        item.categoryName(), item.priceMinCents(), item.priceMaxCents(),
                        item.stockLevel() == null ? StockLevel.OUT_OF_STOCK.name() : item.stockLevel().name(),
                        item.recommended()))
                .toList();
        return new InternalToolDtos.ProductSearchResult(items, page.total());
    }

    /**
     * 商品快照：标题/品牌/分类取自上架视图（非上架按商品不存在处理），SKU 列表含停用项并标注状态。
     *
     * <p>另给出 {@code minEnabledSkuPriceCents}，避免模型把"最低价"说成商品主价格。
     */
    public InternalToolDtos.ProductDetail productDetail(Long id) {
        ProductDtos.ProductDetailView product = productQueryService.detail(id, null);
        List<AdminProductDtos.SkuView> skus = adminProductService.skus(id);
        List<InternalToolDtos.SkuItem> skuItems = skus.stream()
                .sorted(Comparator.comparing(AdminProductDtos.SkuView::id))
                .map(sku -> new InternalToolDtos.SkuItem(sku.id(), sku.specLabel(), sku.priceCents(),
                        StockLevel.fromTotal(sku.stock() == null ? 0 : sku.stock()).name(), sku.status().name()))
                .toList();
        Long minEnabledPrice = skus.stream()
                .filter(sku -> sku.status() == SkuStatus.ENABLED && sku.priceCents() != null)
                .map(AdminProductDtos.SkuView::priceCents)
                .min(Long::compareTo)
                .orElse(0L);
        return new InternalToolDtos.ProductDetail(product.id(), product.title(), product.brand(),
                product.categoryName(), minEnabledPrice, skuItems);
    }

    /** 按关键词召回可见文章；正文命中才附节选，与进程内引擎的注入口径一致。 */
    public InternalToolDtos.ArticleSearchResult searchArticles(InternalToolDtos.ArticleSearchRequest request) {
        int limit = clamp(request.limit(), MAX_ARTICLES);
        List<String> keywords = AiSearchTerms.keywords(request.query());
        if (keywords.isEmpty())
            return new InternalToolDtos.ArticleSearchResult(List.of());
        List<InternalToolDtos.ArticleItem> items = knowledgeMapper.searchArticles(keywords).stream()
                .limit(limit)
                .map(row -> new InternalToolDtos.ArticleItem(row.getId(), row.getTitle(), row.getSummary(),
                        excerptIfBodyHit(row, keywords)))
                .toList();
        return new InternalToolDtos.ArticleSearchResult(items);
    }

    /** 当前用户购物车摘要；只返回条目与状态，不含价格计算。 */
    public InternalToolDtos.CartSummary cartSummary(Long userId) {
        CartDtos.CartView cart = cartService.list(userId);
        List<InternalToolDtos.CartItem> items = cart.items().stream()
                .map(item -> new InternalToolDtos.CartItem(item.skuId(), item.productId(), item.title(),
                        item.quantity(), item.state().name()))
                .toList();
        return new InternalToolDtos.CartSummary(items, items.size());
    }

    /** 读取当前用户最近订单，默认三条、最多五条，沿用订单列表排序。 */
    public InternalToolDtos.OrderSummaryResult recentOrders(Long userId, Integer limit) {
        int size = limit == null || limit < 1 ? 3 : Math.min(limit, 5);
        var page = orderService.list(userId, new PageQuery(1, size));
        return new InternalToolDtos.OrderSummaryResult(page.items().stream()
                .map(item -> new InternalToolDtos.OrderSummary(item.id(), item.orderNo(), item.status(),
                        item.totalPriceCents(), item.itemCount(), item.createdAt()))
                .toList());
    }

    private String excerptIfBodyHit(ArticleSearchRow row, List<String> keywords) {
        String content = row.getContent();
        if (content == null || content.isBlank())
            return null;
        boolean bodyHit = keywords.stream().anyMatch(content::contains);
        return bodyHit ? AiSearchTerms.excerpt(content, keywords) : null;
    }

    private static int clamp(Integer value, int max) {
        if (value == null || value < 1)
            return max;
        return Math.min(value, max);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
