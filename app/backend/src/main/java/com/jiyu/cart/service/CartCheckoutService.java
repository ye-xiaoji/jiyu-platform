package com.jiyu.cart.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.jiyu.cart.entity.CartItemDO;
import com.jiyu.cart.mapper.CartItemMapper;
import java.util.Collection;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** 订单结算的购物车边界；锁与删除均参与调用方现有事务。 */
@Service
@RequiredArgsConstructor
public class CartCheckoutService {
    private final CartItemMapper cartItemMapper;

    public record CartLine(Long skuId, Integer quantity) {
    }

    /** 保留 Mapper 的 FOR UPDATE 和排序，不另开事务释放锁。 */
    public List<CartLine> lockLines(Long userId) {
        return cartItemMapper.selectForUpdateByUserId(userId).stream()
                .map(item -> new CartLine(item.getSkuId(), item.getQuantity())).toList();
    }

    /** 保留逐行按用户和 SKU 删除的消费语义及顺序。 */
    public void removeLines(Long userId, Collection<Long> skuIds) {
        for (Long skuId : skuIds) {
            cartItemMapper.delete(new LambdaQueryWrapper<CartItemDO>().eq(CartItemDO::getUserId, userId)
                    .eq(CartItemDO::getSkuId, skuId));
        }
    }
}
