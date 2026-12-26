# 02 · 设计系统

> 岐黄问诊 / Qihuang Inquiry · v1 · 2026-12-21

## 2.1 视觉概念：纸上的脉案

界面像一位严谨、安静的医者，在暖米色的纸上留下一份案卷，而不是病房电子屏：

- **纸**：#f4efe2 为主面；卡片略亮 #fbf8f0；用细线、轻微阴影而不是大面积纯白。
- **松烟墨**：#1b2a22 正文；标题用宋体 / 思源宋体，有书卷感。
- **松绿**：#1e4538，主操作和确认；深浅绿色层级形成品牌识别。
- **朱砂**：#a74331，只做警示与少量强调；不用于普通主按钮。
- **赭石 / 金**：#af8442，用于 source 颜色与小装饰。
- 装饰之一：一条“脉线” SVG，从水平线中穿出一个跳动后回归——隐喻“感知、判断、回到平静”。
- 纸感背景：低对比径向渐变 + 极轻的线性颗粒（CSS，不引图片资源）。

## 2.2 Design Tokens

| Token | 值 | 用途 |
|---|---|---|
| --paper | #f4efe2 | body 背景 |
| --paper-raised | #fbf8f0 | 卡片 / 输入框 |
| --paper-deep | #e7ddc9 | 插画、选中背景 |
| --ink | #1b2a22 | 主要文字 |
| --ink-2 | #32463c | 副文字 |
| --muted | #5f6f65 | 辅助说明（最低对比不低于 4.5:1） |
| --line | rgba(27,42,34,.14) | 分隔线 / 边框 |
| --line-strong | rgba(27,42,34,.28) | hover / 强调边框 |
| --pine | #1e4538 | 主按钮 / 品牌 |
| --pine-2 | #2f5a49 | hover |
| --jade | #5c7b67 | 次强调 |
| --cinnabar | #a74331 | 警示 / 强调 |
| --gold | #af8442 | 装饰、评分细条 |
| --mist | #dce5da | tag 背景 / 图表 |
| --warning-soft | #f5e0d8 | 警示背景 |
| --shadow-soft | 0 18px 52px rgba(25,40,31,.08) | 卡片 |
| --shadow-lift | 0 26px 72px rgba(25,40,31,.14) | hover |
| --radius-sm | 10px | 输入框 / 小按钮 |
| --radius-md | 18px | 卡片 |
| --radius-lg | 28px | hero / 大容器 |
| --radius-pill | 999px | pills |

字号（clamp 流体）：

| 用途 | Token | 规格 |
|---|---|---|
| Hero display | --text-display | clamp(3.6rem, 8.5vw, 7.4rem) / .96 / 600 |
| Page title | --text-title | clamp(2.2rem, 4.5vw, 4.4rem) |
| Section title | --text-h2 | clamp(1.5rem, 2.6vw, 2.2rem) |
| Card title | --text-h3 | 1.15-1.45rem |
| Body | --text-body | 1rem (16px) / 1.75 |
| Small | --text-small | .875rem / 1.5 |
| Label | --text-label | .72rem; letter-spacing .14em; text-transform: uppercase; mono |

字体栈：

- Display: "Songti SC", "STSong", "Noto Serif SC", "Source Han Serif SC", serif
- Sans: "PingFang SC", "Hiragino Sans GB", "Microsoft YaHei", system-ui, sans-serif
- Mono: ui-monospace, "SFMono-Regular", Menlo, Consolas, monospace

间距：4px 基准（4/8/12/16/24/32/48/64/96）。页面容器：max-width 1240px；水平 padding clamp(20px, 4vw, 48px)。栅格：12 列，gap 24px。

## 2.3 组件清单与 Spec

### Button

- Primary: pine 背景，纸色文字；hover pine-2；圆角 pill；高度 48px（sm 36px）。
- Secondary: 透明底 + 1px 深色 line；hover 变 --paper-deep。
- Text link: 下划线动效（background-size 0 到 100%）；cinnabar dot。
- 状态：hover / active（translateY(1px)）/ disabled (opacity .45, not-allowed) / loading（圆点脉冲 + 文案）。
- Focus: 2px 实线 focus，offset 3px。

### TopNav / AppShell

- 76px 高 sticky 顶栏，backdrop-filter: blur(16px) + translucent paper。
- 左：朱红“岐”字印章方形 logo（旋转 -2deg）+ 岐黄问诊 / QIHUANG INQUIRY 双行。
- 中：首页 / 问诊台 / 问诊档案 / 知识库 / 指南；活跃链接下方 1px 朱砂线，aria-current。
- 右：pill “开始问诊”。
- <= 900px：隐藏链接，显示菜单图标；展开向下纸卡菜单。
- 底部 footer：建站初衷、免责声明、文档链接。

### 首页 Hero

- eyebrow: 两侧短横线 + 小字 “四诊合参 · 知识为凭”。
- h1 两行：“观其脉证，知犯何逆。” 衬线、clamp；第二行用绿色。
- subtitle：2 行，最大宽度 34em。
- call-to-action 两个。
- 四诊圆盘：320-400px 的圆 + 4 个圆点（望闻问切） + 中心“诊/案”字；CSS 旋转/半线。
- 数据带：4 个 metrics，用 stats 接口数据；细线分隔，不用重卡片。
- 流程三步：序号用衬线大字与细线；hover 轻微抬起。
- 数据 source 卡片：4 张；每张有 source 序数、数量、描述和 “进入知识库 →”。

### 表单

- 标签：mono 小字 + 汉字主标签；必需字段后有朱红小点。
- 输入：paper-raised 背景，1px line，radius 10，padding 14-16px，focus 2px pine ring。
- textarea：min-height 120（主诉 160）；字数 counter 右下角。
- 四诊卡片：2x2；左侧一枚细线圆章（望/闻/问/切），右侧 title+subtitle。
- chips：浅雾绿背景，hover 深一点；“+ 失眠”。
- 校验：field error 小字 cinnabar；服务端 error 在按钮上方 block alert。
- 草稿高亮：一个细小圆点 + “草稿已自动保存”，不抢注意力。

### Source 徽章与颜色

| source | 中文 | 色 |
|---|---|---|
| formula | 方剂 | pine #1e4538 |
| herb | 中药材 | gold #af8442 |
| theory | 典籍理论 | ink-2 #32463c |
| article | 综合知识 | cinnabar #a74331 |

### Cards

- quote / recommendation: paper-raised，1px line，radius 18，padding 24，hover 升 2px + shadow-lift。
- excerpt 最多 3 行（line-clamp 3）；标题用衬线 1.25rem。
- score 条：4px 高、背景 mist、填充 gold；数值用等宽小字。
- matched terms 用浅绿 pill。

### 其它状态组件

- Skeleton：linear-gradient 闪烁；按目标卡片形状排版；aria-busy。
- EmptyState：脉线小图（SVG）+ 标题 + 说明 + 可选按钮。
- ErrorState：1px 朱砂浅框 + 可重试。
- Toast / Notice：右上或页面顶部 inline；role=status / alert。
- Dialog / Sheet：语义 dialog，paper 背景；宽 720（sheet 640）；ESC 与遮罩点击关闭；打开时锁 body scroll。
- UrgentBanner：cinnabar 左 4px 线 + 警示词 chips + “立即拨打 120”。
- StatusPill：ANALYZED = 松绿小圆；COMPLETED = 金/松实心 “已归档”。

## 2.4 动效

- 页面进入：fade-up 360ms，无回弹。
- 卡片 hover：translateY(-2px)，180ms。
- CTA arrow：translateX(3px)。
- 四诊圆盘：非常慢的 rotate（可选，50s linear 无限）——prefers-reduced-motion 下静止。
- 加载：pulse 700ms + skeleton shimmer；不玩闪烁。
- 只动 transform / opacity / background-color；不做 layout shifting 动画。

## 2.5 响应式

| 宽度 | 处理 |
|---|---|
| >= 1120 | 12 列，hero 两栏，workbench 主栏 + sticky side，knowledge 侧栏 + 结果 |
| 900-1119 | 间距缩，hero 仍两栏，卡片可两列 |
| 600-899 | 主布局单栏，四诊 2 列；nav 折叠；sidebar 放到内容后 |
| < 600 | 四诊单列；title clamp 缩小；按钮整行；输入 16px 防 iOS zoom；隐藏装饰圆盘 |

## 2.6 无障碍与质感细节

- 所有可点击元素 >=44px 高（文字导航 40px）。
- :focus-visible 为 2px 实线 pine，offset 3px。
- 图标均 aria-hidden；图标按钮需 aria-label。
- 不将 color 作为唯一状态；文本必须同时存在。
- 阴影和圆角不过度；避免卡片套卡片与同质化玻璃拟态。
- 读屏顺序以 DOM 为准；装饰元素 aria-hidden=true。

## 2.7 代码落点

- Token：src/styles/tokens.css
- base / typography：src/styles/base.css
- layout / header / footer：src/styles/layout.css
- components：src/styles/components.css
- page-specific：src/styles/pages.css
- 所有源码只引用 CSS variables，不直接写颜色（图表内除外）。
