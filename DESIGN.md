---
name: 机域 RoboSphere
description: 面向机器人软硬件的商城、技术社区与 AI 探索平台
colors:
  primary: "#2A6F97"
  primary-deep: "#17324D"
  primary-hover: "#205B7E"
  neutral-bg: "#F5F8FA"
  surface: "#FFFFFF"
  surface-soft: "#E9F3F6"
  ink: "#20303D"
  muted: "#697B86"
  border: "#E0E8ED"
  mint: "#D9F5EE"
  cyan: "#8DE1E3"
rounded:
  xs: "5px"
  sm: "8px"
  md: "12px"
  lg: "16px"
  hero: "20px"
spacing:
  xs: "6px"
  sm: "10px"
  md: "16px"
  lg: "24px"
  xl: "40px"
  section: "68px"
typography:
  display:
    fontFamily: "Inter, PingFang SC, Microsoft YaHei, sans-serif"
    fontSize: "clamp(2.75rem, 5vw, 4.25rem)"
    fontWeight: 750
    lineHeight: 1.08
    letterSpacing: "-0.04em"
  headline:
    fontFamily: "Inter, PingFang SC, Microsoft YaHei, sans-serif"
    fontSize: "28px"
    fontWeight: 700
    lineHeight: 1.2
    letterSpacing: "-0.025em"
  title:
    fontFamily: "Inter, PingFang SC, Microsoft YaHei, sans-serif"
    fontSize: "16px"
    fontWeight: 600
    lineHeight: 1.35
  body:
    fontFamily: "Inter, PingFang SC, Microsoft YaHei, sans-serif"
    fontSize: "13px"
    fontWeight: 400
    lineHeight: 1.65
  label:
    fontFamily: "Inter, PingFang SC, Microsoft YaHei, sans-serif"
    fontSize: "11px"
    fontWeight: 700
    lineHeight: 1.2
    letterSpacing: "0.08em"
components:
  button-primary:
    backgroundColor: "{colors.primary}"
    textColor: "{colors.surface}"
    typography: "{typography.label}"
    rounded: "{rounded.sm}"
    padding: "0 20px"
    height: "45px"
  button-ghost:
    backgroundColor: "transparent"
    textColor: "{colors.primary}"
    typography: "{typography.label}"
    rounded: "{rounded.sm}"
    padding: "0 8px"
    height: "36px"
  search-field:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    rounded: "{rounded.sm}"
    padding: "0 11px"
    height: "36px"
  content-card:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    rounded: "{rounded.md}"
    padding: "10px"
---

# Design System: 机域

## 1. Overview

**Creative North Star: “人与机器人共同成长的工作台”**

机域的界面像一个开放的机器人工作台：这里既有可被观察和选择的机器人产品，也有正在进行中的实验、项目和技术讨论。视觉需要让用户感到可靠、清晰和愿意继续探索，而不是被强烈的特效吸引注意力。

整体采用浅色基础、深蓝文字和低比例青色强调，形成明亮的技术氛围。商城承担清晰的选择和购买路径，社区承担持续的内容交流，AI 助手承担连接商品、文章和问题的探索入口。系统明确拒绝过度炫酷的赛博朋克、普通电商模板和呆板的后台模板感。

**Key Characteristics:**

- 浅色、留白充足、信息清晰
- 深蓝承载可靠感，蓝青色承载探索感
- 卡片用于内容分组，不作为无意义的装饰网格
- 交互反馈轻量、快速、可预期
- 产品展示与技术内容共享同一套视觉语言

## 2. Colors

这是一套以深蓝为锚、蓝青为探索信号、冷白为工作台背景的克制科技色彩系统。

### Primary

- **工作台蓝**：用于主要 CTA、链接、选中状态和品牌交互入口。
- **深海墨蓝**：用于标题、导航强调、AI 面板和高对比背景。
- **行动蓝**：用于主要按钮 hover 和交互反馈，保持与主色同一色相。

### Tertiary

- **实验青**：用于 AI 光点、机器人状态指示和关键科技细节，不作为大面积背景。
- **协作薄荷**：用于成功状态、AI 辅助区域和轻量提示。

### Neutral

- **冷白工作台**：页面基础背景，保证长页面阅读的轻盈感。
- **设备白**：内容卡片、输入框和商品表面的基础颜色。
- **技术墨色**：正文和商品名称，保证信息可读性。
- **雾灰文字**：辅助说明和时间信息，只用于次要信息。
- **结构边界灰**：卡片、分区和输入框边界。
- **浅蓝承托**：图标底色、次级按钮和商品信息的轻量承托。

**The Signal Color Rule.** 工作台蓝和实验青只标记“可以行动”或“正在运行”的信息；禁止用强调色填满整个页面。

## 3. Typography

**Display Font:** Inter（中文使用 PingFang SC、Microsoft YaHei 回退）  
**Body Font:** Inter（中文使用 PingFang SC、Microsoft YaHei 回退）  
**Label/Mono Font:** Arial 用于英文品牌副标题、设备标签和短技术标识。

**Character:** 字体系统保持现代、理性和易读。标题使用较紧凑的字距建立技术产品感，正文保持舒展，避免把社区内容做成宣传海报。

### Hierarchy

- **Display**（750，`clamp(2.75rem, 5vw, 4.25rem)`，1.08）：首页主标题和品牌核心宣言。
- **Headline**（700，28px，1.2）：页面区块标题。
- **Title**（600，16px，1.35）：商品、动态和文章标题。
- **Body**（400，13px，1.65）：说明、摘要和 AI 对话；长文本行宽控制在 65–75ch 内。
- **Label**（700，11px，1.2，适度字距）：分类、状态、导航辅助和设备标签。

**The Readable Workshop Rule.** 技术内容优先保证阅读，不用过小的灰字、过度压缩的行高或装饰性大标题牺牲信息密度。

## 4. Elevation

系统采用“平面为主、状态抬升”的混合方式。普通内容依靠冷白表面、细边界和分区留白建立层次；商品卡片和 AI 面板只在悬停、打开或需要聚焦时使用柔和阴影。阴影用于说明空间关系，不用于制造玻璃拟态效果。

### Shadow Vocabulary

- **设备悬浮**（`0 24px 55px rgba(45, 92, 112, 0.17)`）：仅用于首页机器人视觉主体。
- **面板开启**（`-18px 0 44px rgba(23, 50, 77, 0.12)`）：用于 AI 侧面板与页面的层级分离。
- **浮动入口**（`0 9px 24px rgba(23, 50, 77, 0.20)`）：用于固定 AI 助手入口，帮助用户识别可操作性。

**The Flat-By-Default Rule.** 内容卡片默认不叠加宽大阴影；需要层级时优先使用背景、边界和留白。

## 5. Components

### Buttons

- **Shape:** 轻微圆角，动作按钮使用 8px，不使用夸张的超圆角卡片。
- **Primary:** 工作台蓝背景、白色文字、45px 高、左右 20px 内边距。
- **Hover / Focus:** 背景转为行动蓝并轻微上移 2px；键盘聚焦必须提供清晰的外轮廓。
- **Secondary / Ghost:** 透明背景、工作台蓝文字，用于“查看全部”“继续探索”等低风险动作。

### Chips

- **Style:** 5px 圆角、浅灰或浅蓝背景、11px 文字；用于内容分类和技术标签。
- **State:** 求助或待解决状态可使用低饱和暖色提示，但不使用高饱和警示红作为常态装饰。

### Cards / Containers

- **Corner Style:** 内容卡片 12px，商品大视觉容器 14px，机器人主体展示容器最多 20px。
- **Background:** 设备白为主，商品视觉区域可使用深蓝、紫蓝、青绿等低饱和技术色块。
- **Shadow Strategy:** 遵循 Elevation 的状态抬升规则。
- **Border:** 使用结构边界灰的完整细边界，不使用彩色侧边条。
- **Internal Padding:** 普通内容 16px，商品卡片外层 10px、信息区 17px 左右。

### Inputs / Fields

- **Style:** 白色背景、结构边界灰、8px 圆角、36–42px 高。
- **Focus:** 边界切换为工作台蓝，并显示低强度蓝色 focus ring。
- **Error / Disabled:** 错误状态使用清晰文字和完整边界表达；禁用状态降低对比度但保持可读，不只依靠颜色区分。

### Navigation

- **Style:** 顶部导航保持轻量，品牌位于左侧，主要入口居中，搜索和购物车位于右侧。
- **Active:** 深海墨蓝文字加底部小圆点，不使用粗重色条。
- **Mobile:** 导航允许换行，搜索、购物车和登录控件保持紧凑；AI 浮动入口移动到右下角安全区域。

### AI Assistant

- **Signature:** AI 助手是固定入口加右侧抽屉，而不是独立占据首页的大型聊天页面。
- **Panel:** 冷白面板、深蓝标题、薄荷状态提示、蓝色用户消息气泡；支持快捷问题和后续商品/文章推荐结果。
- **Motion:** 面板使用短距离滑入；启用 `prefers-reduced-motion` 时取消位移动画，仅保留即时显示。

## 6. Do's and Don'ts

### Do:

- **Do** 使用浅色冷白工作台背景和深蓝文字，保持技术内容的长时间可读性。
- **Do** 用工作台蓝标记主要行动，用实验青表达运行中、AI 和机器人状态。
- **Do** 让商品图、项目进展和技术文章成为页面视觉主角。
- **Do** 通过完整流程设计商城：浏览、SKU 选择、购物车、订单和模拟支付。
- **Do** 保留响应式布局，并为键盘聚焦、视频封面、图片替代文本和减少动效提供基础支持。

### Don't:

- **Don't** 使用过度炫酷的赛博朋克、霓虹发光和游戏化视觉。
- **Don't** 套用普通电商模板，做成呆板的商品瀑布流。
- **Don't** 堆叠复杂的后台式表格、指标和装饰性卡片。
- **Don't** 使用彩色粗侧边条、渐变文字或默认玻璃拟态作为主要装饰。
- **Don't** 让社区内容脱离机器人软硬件主题，或把平台做成泛社交产品。
- **Don't** 在同一页面重复堆出完全相同的图标卡片网格；卡片必须服务于信息分组。
