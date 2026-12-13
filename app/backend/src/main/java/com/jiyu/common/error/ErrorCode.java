package com.jiyu.common.error;

/**
 * 系统级错误码。错误码一经上线即视为接口契约：前端按 name 分支展示，<b>语义与文案不可随意变更</b>，只能新增。
 *
 * <p>业务错误码由对应业务模块按需扩充，不在公共枚举中一次性穷举；默认文案可直接展示给用户，保持口语化。
 */
public enum ErrorCode {
    EMAIL_SEND_FAILED("验证码发送失败，请稍后重试"),
    INTERNAL_ERROR("系统内部错误"),
    VALIDATION_ERROR("参数校验失败"),
    // —— 账号与认证 ——
    USERNAME_TAKEN("用户名已被占用"),
    EMAIL_TAKEN("该邮箱已注册"),
    EMAIL_UNCHANGED("新邮箱不能与当前邮箱相同"),
    EMAIL_NOT_VERIFIED("请先完成邮箱验证"),
    ACCOUNT_DISABLED("账号已被禁用"),
    PASSWORD_CHANGE_REQUIRED("首次登录需先修改密码"),
    USER_NOT_FOUND("用户不存在"),
    USER_STATUS_INVALID("用户状态不允许该操作"),
    SELF_STATUS_CHANGE_FORBIDDEN("不能禁用或解禁当前账号"),
    ADMIN_STATUS_CHANGE_FORBIDDEN("管理员账号不允许本轮状态变更"),
    CREDENTIALS_INVALID("用户名或密码错误"),
    VERIFICATION_CODE_INVALID("验证码错误或已失效"),
    VERIFICATION_TOO_MANY_ATTEMPTS("验证码错误次数过多，请稍后再试"),
    VERIFICATION_DAILY_LIMIT("验证码发送次数已达上限，请明天再试"),
    RESEND_TOO_FREQUENT("发送过于频繁，请稍后再试"),
    REFRESH_TOKEN_INVALID("登录状态已失效，请重新登录"),
    TOKEN_INVALID("登录状态无效"),
    TOKEN_EXPIRED("登录状态已过期"),
    AUTH_REQUIRED("请先登录"),
    FORBIDDEN("无权访问"),
    NOT_FOUND("接口不存在"),
    METHOD_NOT_ALLOWED("请求方法不被允许"),
    // —— 商品 / 购物车 / 订单 ——
    PRODUCT_NOT_FOUND("商品不存在或已下架"),
    SKU_UNAVAILABLE("商品规格暂不可购买"),
    INSUFFICIENT_STOCK("库存不足"),
    CART_ITEM_NOT_FOUND("购物车条目不存在"),
    ORDER_NOT_FOUND("订单不存在"),
    ORDER_STATE_INVALID("订单状态不允许该操作"),
    ORDER_STOCK_CONFLICT("库存状态已变化，请重试"),
    VERSION_CONFLICT("数据已被其他操作修改，请刷新后重试"),
    MOCK_PAYMENT_FAILED("模拟支付失败，请重试"),
    ORDER_AMOUNT_INVALID("订单金额超出允许范围"),
    EMPTY_CART("没有可结算的商品"),
    CONTENT_NOT_FOUND("内容不存在或已删除"),
    // —— 购买意向 ——
    PURCHASE_INTENT_STATE_INVALID("购买意愿状态不允许该操作"),
    PURCHASE_INTENT_DUPLICATED("你对该商品的同类意向仍在处理中，可在“我的购买意愿”查看或撤回"),
    // —— AI 助手 ——
    AI_NOT_CONFIGURED("AI 助手尚未配置，请联系管理员"),
    AI_UNAVAILABLE("AI 服务暂时不可用，请稍后重试"),
    AI_QUOTA_EXCEEDED("今日 AI 调用次数已用完，请明天再试"),
    AI_MESSAGE_TOO_LONG("消息过长，请控制在 2000 个字符以内"),
    AI_SESSION_MESSAGE_LIMIT("该会话消息数已达上限，请新建会话"),
    AI_SESSION_NOT_FOUND("AI 会话不存在"),
    SERVICE_TICKET_NOT_FOUND("售后工单不存在"),
    // —— 媒体 ——
    MEDIA_TYPE_NOT_ALLOWED("媒体类型不被允许"),
    MEDIA_EMPTY_FILE("媒体文件不能为空"),
    MEDIA_TOO_LARGE("媒体文件超过大小限制"),
    MEDIA_INVALID_IMAGE("图片内容无效"),
    MEDIA_NOT_FOUND("媒体不存在"),
    MEDIA_IN_USE("媒体正在被引用，不能删除"),
    MEDIA_STORAGE_FAILED("媒体存储操作失败");

    private final String defaultMessage;

    ErrorCode(String defaultMessage) {
        this.defaultMessage = defaultMessage;
    }

    public String getDefaultMessage() {
        return defaultMessage;
    }
}
