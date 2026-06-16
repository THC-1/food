"""
EatNow 项目介绍 PPT 生成脚本 v2
- 无 emoji
- 重点：AI 智能推荐 + 数据库设计
- 存储：MySQL 主库 + MongoDB + RustFS 图片
"""
from pptx import Presentation
from pptx.util import Inches, Pt
from pptx.dml.color import RGBColor
from pptx.enum.text import PP_ALIGN
from pptx.enum.shapes import MSO_SHAPE

# ── 颜色常量 ──
WHITE = RGBColor(0xFF, 0xFF, 0xFF)
BLACK = RGBColor(0x1A, 0x1A, 0x2E)
DARK_BG = RGBColor(0x16, 0x21, 0x3E)
ACCENT = RGBColor(0xE9, 0x4B, 0x35)
ACCENT2 = RGBColor(0x0F, 0x9D, 0x58)
ACCENT3 = RGBColor(0x42, 0x85, 0xF4)
ACCENT4 = RGBColor(0xF4, 0xB4, 0x00)
LIGHT_BG = RGBColor(0xF8, 0xF9, 0xFA)
GRAY = RGBColor(0x6C, 0x75, 0x7D)
CARD_BG = RGBColor(0xFF, 0xFF, 0xFF)
PURPLE = RGBColor(0x9C, 0x27, 0xB0)
TEAL = RGBColor(0x00, 0x96, 0x88)

prs = Presentation()
prs.slide_width = Inches(13.333)
prs.slide_height = Inches(7.5)
W = prs.slide_width
H = prs.slide_height


def add_bg(slide, color):
    fill = slide.background.fill
    fill.solid()
    fill.fore_color.rgb = color


def add_shape(slide, left, top, width, height, fill_color, line_color=None, radius=None):
    shape = slide.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, left, top, width, height)
    shape.fill.solid()
    shape.fill.fore_color.rgb = fill_color
    if line_color:
        shape.line.color.rgb = line_color
        shape.line.width = Pt(1)
    else:
        shape.line.fill.background()
    if radius is not None:
        shape.adjustments[0] = radius
    return shape


def add_rect(slide, left, top, width, height, fill_color):
    shape = slide.shapes.add_shape(MSO_SHAPE.RECTANGLE, left, top, width, height)
    shape.fill.solid()
    shape.fill.fore_color.rgb = fill_color
    shape.line.fill.background()
    return shape


def add_text(slide, left, top, width, height, text, font_size=18, color=BLACK,
             bold=False, alignment=PP_ALIGN.LEFT, font_name="微软雅黑"):
    txBox = slide.shapes.add_textbox(left, top, width, height)
    tf = txBox.text_frame
    tf.word_wrap = True
    p = tf.paragraphs[0]
    p.text = text
    p.font.size = Pt(font_size)
    p.font.color.rgb = color
    p.font.bold = bold
    p.font.name = font_name
    p.alignment = alignment
    return txBox


def add_multiline(slide, left, top, width, height, lines, font_size=16,
                  color=BLACK, line_spacing=1.5, font_name="微软雅黑", bold=False):
    txBox = slide.shapes.add_textbox(left, top, width, height)
    tf = txBox.text_frame
    tf.word_wrap = True
    for i, item in enumerate(lines):
        if isinstance(item, str):
            txt, clr, bld = item, color, bold
        elif len(item) == 2:
            txt, clr = item
            bld = bold
        else:
            txt, clr, bld = item
        p = tf.paragraphs[0] if i == 0 else tf.add_paragraph()
        p.text = txt
        p.font.size = Pt(font_size)
        p.font.color.rgb = clr
        p.font.bold = bld
        p.font.name = font_name
        p.space_after = Pt(font_size * (line_spacing - 1))
    return txBox


def slide_title(slide, title, subtitle=None, bg_color=LIGHT_BG):
    add_bg(slide, bg_color)
    add_rect(slide, Inches(0), Inches(0), W, Inches(0.06), ACCENT)
    add_text(slide, Inches(0.8), Inches(0.3), Inches(11), Inches(0.55),
             title, font_size=30, color=BLACK, bold=True)
    if subtitle:
        add_text(slide, Inches(0.8), Inches(0.8), Inches(11), Inches(0.4),
                 subtitle, font_size=16, color=GRAY)
    add_rect(slide, Inches(0.8), Inches(1.15), Inches(1.5), Pt(3), ACCENT)


def add_flow_arrow(slide, left, top, width=Inches(0.3)):
    shape = slide.shapes.add_shape(MSO_SHAPE.RIGHT_ARROW, left, top, width, Inches(0.25))
    shape.fill.solid()
    shape.fill.fore_color.rgb = RGBColor(0xBD, 0xBD, 0xBD)
    shape.line.fill.background()


def num_circle(slide, x, y, num, clr):
    circle = s.shapes.add_shape(MSO_SHAPE.OVAL, x, y, Inches(0.4), Inches(0.4))
    circle.fill.solid()
    circle.fill.fore_color.rgb = clr
    circle.line.fill.background()
    add_text(slide, x, y + Pt(2), Inches(0.4), Inches(0.35),
             str(num), font_size=16, color=WHITE, bold=True, alignment=PP_ALIGN.CENTER)


# ═══════════════════════════════════════
# P1 · 封面
# ═══════════════════════════════════════
s = prs.slides.add_slide(prs.slide_layouts[6])
add_bg(s, DARK_BG)
add_text(s, Inches(1), Inches(1.8), Inches(11), Inches(1.2),
         "EatNow", font_size=60, color=WHITE, bold=True, alignment=PP_ALIGN.CENTER)
add_text(s, Inches(1), Inches(2.9), Inches(11), Inches(0.7),
         "校园餐饮智能平台", font_size=32, color=ACCENT, alignment=PP_ALIGN.CENTER)
add_text(s, Inches(1), Inches(3.7), Inches(11), Inches(0.5),
         "让每一餐都值得期待", font_size=18, color=RGBColor(0xA0, 0xA0, 0xB0), alignment=PP_ALIGN.CENTER)
tags = ["微信小程序", "Web 管理后台", "AI 智能推荐"]
tag_w = Inches(2.2)
start_x = Inches(3.5)
for i, tag in enumerate(tags):
    x = start_x + i * (tag_w + Inches(0.3))
    shape = add_shape(s, x, Inches(4.8), tag_w, Inches(0.45), RGBColor(0x2A, 0x3A, 0x5C), radius=0.15)
    shape.line.color.rgb = ACCENT
    shape.line.width = Pt(1.5)
    add_text(s, x, Inches(4.82), tag_w, Inches(0.4), tag, font_size=14, color=WHITE, alignment=PP_ALIGN.CENTER)
add_text(s, Inches(0), Inches(6.5), W, Inches(0.4),
         "Spring Boot  ·  Vue 3  ·  uni-app  ·  MySQL  ·  MongoDB  ·  Qdrant  ·  RustFS  ·  DeepSeek",
         font_size=13, color=RGBColor(0x70, 0x70, 0x90), alignment=PP_ALIGN.CENTER)


# ═══════════════════════════════════════
# P2 · 项目总览
# ═══════════════════════════════════════
s = prs.slides.add_slide(prs.slide_layouts[6])
slide_title(s, "项目总览", "面向高校学生的校园餐饮发现与管理全栈平台")

add_text(s, Inches(0.8), Inches(1.5), Inches(4), Inches(0.35),
         "三端架构", font_size=18, color=BLACK, bold=True)
endpoints = [
    ("学生端 · 微信小程序", "uni-app / Vue 3 / Vite\n饭点盲盒 · AI 推荐 · 社区 · 下单"),
    ("商家端 · 微信小程序", "集成在小程序内\n菜品管理 · 经营分析 · 结算 · 反馈"),
    ("管理后台 · Web", "Vue 3 / Pinia / Vite\n运营总览 · 用户/商家/菜品管理 · 审核"),
]
for i, (title, desc) in enumerate(endpoints):
    y = Inches(2.0) + i * Inches(1.5)
    add_shape(s, Inches(0.8), y, Inches(5.2), Inches(1.25), CARD_BG, line_color=RGBColor(0xE0, 0xE0, 0xE0), radius=0.03)
    add_rect(s, Inches(0.8), y, Pt(5), Inches(1.25), ACCENT3)
    add_text(s, Inches(1.1), y + Inches(0.12), Inches(4.5), Inches(0.3), title, font_size=15, color=BLACK, bold=True)
    add_text(s, Inches(1.1), y + Inches(0.45), Inches(4.5), Inches(0.7), desc, font_size=12, color=GRAY)

add_text(s, Inches(6.8), Inches(1.5), Inches(5.5), Inches(0.35),
         "技术栈", font_size=18, color=BLACK, bold=True)
techs = [
    ("后端", "Spring Boot 3.5 · Java 17 · MyBatis-Plus", ACCENT),
    ("主数据库", "MySQL — 全部业务数据，30+ 张表", ACCENT3),
    ("文档数据库", "MongoDB — AI 对话历史、用户画像缓存", ACCENT2),
    ("向量数据库", "Qdrant — 菜品 Embedding 语义检索，1024 维", PURPLE),
    ("对象存储", "RustFS — 菜品图片、社区图片等静态资源", ACCENT4),
    ("AI 能力", "DeepSeek LLM · 阿里云 DashScope Embedding", TEAL),
    ("认证", "JWT · 微信 OAuth · Spring Security", RGBColor(0x79, 0x55, 0x48)),
]
for i, (label, desc, clr) in enumerate(techs):
    y = Inches(2.0) + i * Inches(0.72)
    add_shape(s, Inches(6.8), y, Inches(5.7), Inches(0.6), CARD_BG, line_color=RGBColor(0xE0, 0xE0, 0xE0), radius=0.02)
    add_rect(s, Inches(6.8), y, Pt(5), Inches(0.6), clr)
    add_text(s, Inches(7.05), y + Inches(0.05), Inches(2), Inches(0.25), label, font_size=12, color=clr, bold=True)
    add_text(s, Inches(7.05), y + Inches(0.3), Inches(5.2), Inches(0.25), desc, font_size=10, color=GRAY)


# ═══════════════════════════════════════
# P3 · 系统架构图
# ═══════════════════════════════════════
s = prs.slides.add_slide(prs.slide_layouts[6])
slide_title(s, "系统架构", "前后端分离 · 领域驱动模块化单体 · 多数据源协同")

# 前端层
add_rect(s, Inches(0.8), Inches(1.6), Inches(11.7), Inches(1.3), RGBColor(0xE3, 0xF2, 0xFD))
add_text(s, Inches(0.9), Inches(1.55), Inches(2), Inches(0.3), "前端层", font_size=13, color=ACCENT3, bold=True)
for label, x in [("微信小程序 / uni-app + Vue 3", Inches(1.5)), ("Web 管理后台 / Vue 3 + Pinia", Inches(5.5))]:
    add_shape(s, x, Inches(1.9), Inches(3.2), Inches(0.7), WHITE, radius=0.05)
    add_text(s, x + Inches(0.1), Inches(1.95), Inches(3.0), Inches(0.6), label, font_size=12, color=BLACK, alignment=PP_ALIGN.CENTER)

for x in [Inches(3.1), Inches(7.1)]:
    shape = s.shapes.add_shape(MSO_SHAPE.DOWN_ARROW, x, Inches(2.7), Inches(0.3), Inches(0.3))
    shape.fill.solid(); shape.fill.fore_color.rgb = RGBColor(0xBD, 0xBD, 0xBD); shape.line.fill.background()

add_shape(s, Inches(2.0), Inches(3.1), Inches(8.0), Inches(0.55), DARK_BG, radius=0.08)
add_text(s, Inches(2.0), Inches(3.13), Inches(8.0), Inches(0.5),
         "Spring Boot REST API  ·  JWT 认证  ·  Spring Security  ·  参数校验  ·  角色授权",
         font_size=13, color=WHITE, alignment=PP_ALIGN.CENTER)

shape = s.shapes.add_shape(MSO_SHAPE.DOWN_ARROW, Inches(5.85), Inches(3.7), Inches(0.3), Inches(0.3))
shape.fill.solid(); shape.fill.fore_color.rgb = RGBColor(0xBD, 0xBD, 0xBD); shape.line.fill.background()

add_rect(s, Inches(0.8), Inches(4.1), Inches(11.7), Inches(1.0), RGBColor(0xE8, 0xF5, 0xE9))
add_text(s, Inches(0.9), Inches(4.05), Inches(4), Inches(0.3), "业务模块层（17 个领域模块）", font_size=13, color=ACCENT2, bold=True)
for i, m in enumerate(["用户", "商家", "菜品", "订单", "盲盒", "优惠券", "AI推荐", "社区", "评价", "排行榜", "收藏", "反馈", "结算"]):
    x = Inches(1.0) + i * Inches(0.9)
    add_shape(s, x, Inches(4.4), Inches(0.78), Inches(0.45), WHITE, radius=0.1)
    add_text(s, x, Inches(4.43), Inches(0.78), Inches(0.4), m, font_size=10, color=BLACK, alignment=PP_ALIGN.CENTER)

shape = s.shapes.add_shape(MSO_SHAPE.DOWN_ARROW, Inches(5.85), Inches(5.15), Inches(0.3), Inches(0.3))
shape.fill.solid(); shape.fill.fore_color.rgb = RGBColor(0xBD, 0xBD, 0xBD); shape.line.fill.background()

add_rect(s, Inches(0.8), Inches(5.55), Inches(11.7), Inches(1.5), RGBColor(0xFF, 0xF3, 0xE0))
add_text(s, Inches(0.9), Inches(5.5), Inches(3), Inches(0.3), "数据 & 存储层", font_size=13, color=ACCENT4, bold=True)
for label, x in [
    ("MySQL\n主数据库 · 30+ 表", Inches(1.2)),
    ("MongoDB\nAI 对话 · 用户画像", Inches(4.0)),
    ("Qdrant\n向量检索 · 1024维", Inches(6.8)),
    ("RustFS\n图片资源存储", Inches(9.6)),
]:
    add_shape(s, x, Inches(5.85), Inches(2.2), Inches(0.9), WHITE, radius=0.05)
    add_text(s, x + Inches(0.1), Inches(5.9), Inches(2.0), Inches(0.8), label, font_size=11, color=BLACK, alignment=PP_ALIGN.CENTER)

add_text(s, Inches(9.5), Inches(3.15), Inches(3.5), Inches(0.4),
         "外部: DeepSeek LLM · DashScope · 微信API",
         font_size=10, color=RGBColor(0xA0, 0xA0, 0xB0))


# ═══════════════════════════════════════
# P4 · 核心功能概览
# ═══════════════════════════════════════
s = prs.slides.add_slide(prs.slide_layouts[6])
slide_title(s, "核心功能概览", "学生端 · 商家端 · 管理后台")

add_text(s, Inches(0.8), Inches(1.5), Inches(4), Inches(0.3), "学生端", font_size=16, color=ACCENT, bold=True)
student_f = [
    ("饭点盲盒", "随机/条件/收藏三种模式，加权随机抽取，动画开箱"),
    ("AI 智能推荐", "LLM 对话式推荐，语义向量检索，自然语言偏好"),
    ("菜品排行", "六大榜单：好评/热门/收藏/性价比/新品/反馈"),
    ("美食社区", "图文分享、点赞评论、按食堂口味筛选"),
    ("优惠券", "每日抽奖 + 积分兑换，下单抵扣自动退还"),
    ("在线下单", "选品选券备注下单，微信支付取餐号"),
]
for i, (t, d) in enumerate(student_f):
    y = Inches(1.9) + i * Inches(0.82)
    add_shape(s, Inches(0.8), y, Inches(5.2), Inches(0.7), CARD_BG, line_color=RGBColor(0xE0, 0xE0, 0xE0), radius=0.02)
    add_rect(s, Inches(0.8), y, Pt(4), Inches(0.7), ACCENT)
    add_text(s, Inches(1.05), y + Inches(0.05), Inches(1.5), Inches(0.25), t, font_size=12, color=BLACK, bold=True)
    add_text(s, Inches(1.05), y + Inches(0.33), Inches(4.7), Inches(0.3), d, font_size=10, color=GRAY)

add_text(s, Inches(6.8), Inches(1.5), Inches(2.5), Inches(0.3), "商家端", font_size=16, color=ACCENT2, bold=True)
for i, (t, d) in enumerate([
    ("经营仪表盘", "菜品数·订单·营收·浏览·收藏·评价"),
    ("菜品管理", "上下架·编辑·删除·多维评分"),
    ("AI 经营分析", "LLM 生成经营洞察"),
    ("反馈与结算", "学生反馈处理·账户余额·结算明细"),
]):
    y = Inches(1.9) + i * Inches(1.15)
    add_shape(s, Inches(6.8), y, Inches(2.7), Inches(0.95), CARD_BG, line_color=RGBColor(0xE0, 0xE0, 0xE0), radius=0.03)
    add_rect(s, Inches(6.8), y, Inches(2.7), Pt(3), ACCENT2)
    add_text(s, Inches(6.95), y + Inches(0.1), Inches(2.4), Inches(0.25), t, font_size=12, color=BLACK, bold=True)
    add_text(s, Inches(6.95), y + Inches(0.4), Inches(2.4), Inches(0.5), d, font_size=10, color=GRAY)

add_text(s, Inches(9.8), Inches(1.5), Inches(2.5), Inches(0.3), "管理后台", font_size=16, color=ACCENT3, bold=True)
for i, (t, d) in enumerate([
    ("运营总览", "6项指标·7日趋势·排行"),
    ("用户管理", "账号启用禁用·详情"),
    ("入驻审核", "商家审批·通过/驳回"),
    ("食堂管理", "食堂·店铺·档口 CRUD"),
    ("菜品审核", "上架下架·状态管理"),
    ("评价管理", "审核·删除·图片查看"),
    ("向量索引", "Qdrant 同步·全量重建"),
]):
    y = Inches(1.9) + i * Inches(0.72)
    add_shape(s, Inches(9.8), y, Inches(2.7), Inches(0.6), CARD_BG, line_color=RGBColor(0xE0, 0xE0, 0xE0), radius=0.02)
    add_rect(s, Inches(9.8), y, Pt(3), Inches(0.6), ACCENT3)
    add_text(s, Inches(10.0), y + Inches(0.03), Inches(1.0), Inches(0.25), t, font_size=11, color=BLACK, bold=True)
    add_text(s, Inches(10.0), y + Inches(0.3), Inches(2.3), Inches(0.25), d, font_size=9, color=GRAY)


# ═══════════════════════════════════════
# P5 · 饭点盲盒 实现原理
# ═══════════════════════════════════════
s = prs.slides.add_slide(prs.slide_layouts[6])
slide_title(s, "饭点盲盒 · 实现原理", "游戏化餐饮决策 — 加权随机 + 条件过滤 + 统一抽签池")

add_text(s, Inches(0.8), Inches(1.5), Inches(3), Inches(0.35), "三种抽签模式", font_size=16, color=BLACK, bold=True)
modes = [
    ("RANDOM", "全平台随机", "无过滤条件，从全部抽签池中抽取", ACCENT),
    ("CONDITION", "条件筛选", "最大价格·最低评分·指定食堂·口味标签", ACCENT3),
    ("FAVORITE", "收藏精选", "从用户已收藏菜品中随机抽取", ACCENT2),
]
for i, (title, sub, desc, clr) in enumerate(modes):
    x = Inches(0.8) + i * Inches(2.3)
    add_shape(s, x, Inches(1.95), Inches(2.1), Inches(1.7), CARD_BG, line_color=clr, radius=0.03)
    add_rect(s, x, Inches(1.95), Inches(2.1), Pt(4), clr)
    add_text(s, x + Inches(0.1), Inches(2.1), Inches(1.9), Inches(0.3), title, font_size=14, color=clr, bold=True)
    add_text(s, x + Inches(0.1), Inches(2.4), Inches(1.9), Inches(0.25), sub, font_size=12, color=BLACK, bold=True)
    add_text(s, x + Inches(0.1), Inches(2.7), Inches(1.9), Inches(0.8), desc, font_size=11, color=GRAY)

add_text(s, Inches(0.8), Inches(3.9), Inches(3), Inches(0.35), "核心流程", font_size=16, color=BLACK, bold=True)
flow_steps = [
    ("1. 加载规则", "从 lottery_rule\n读取当前模式配置"),
    ("2. 查询抽签池", "lottery_pool 统一池\n菜品+帖子聚合查询"),
    ("3. 条件过滤", "食堂/价格/评分\n标签/收藏状态"),
    ("4. 加权随机", "累计权重遍历\n抽取 3 个候选"),
    ("5. 记录结果", "lottery_record\nlottery_candidate"),
    ("6. 用户操作", "接受/跳过/收藏\n领券/直接下单"),
]
for i, (title, desc) in enumerate(flow_steps):
    x = Inches(0.8) + i * Inches(2.05)
    add_shape(s, x, Inches(4.35), Inches(1.8), Inches(1.5), CARD_BG, line_color=RGBColor(0xE0, 0xE0, 0xE0), radius=0.03)
    add_text(s, x + Inches(0.05), Inches(4.4), Inches(1.7), Inches(0.3), title, font_size=12, color=ACCENT, bold=True, alignment=PP_ALIGN.CENTER)
    add_text(s, x + Inches(0.05), Inches(4.7), Inches(1.7), Inches(1.0), desc, font_size=10, color=GRAY, alignment=PP_ALIGN.CENTER)
    if i < 5:
        add_flow_arrow(s, x + Inches(1.85), Inches(4.95), Inches(0.15))

add_shape(s, Inches(0.5), Inches(6.1), Inches(12.3), Inches(1.1), RGBColor(0xF5, 0xF5, 0xF5), radius=0.02)
add_text(s, Inches(0.7), Inches(6.2), Inches(11.5), Inches(0.3),
         "关键设计", font_size=14, color=BLACK, bold=True)
add_multiline(s, Inches(0.7), Inches(6.55), Inches(11.5), Inches(0.6), [
    ("lottery_pool 是统一池（菜品 + 帖子），source_type 多态引用（DISH / POST），source_id 指向实际记录", GRAY),
    ("加权随机：累计权重遍历（cumulative weight walk），高评分菜品权重更高，被抽中概率更大", GRAY),
], font_size=12, line_spacing=1.5)


# ═══════════════════════════════════════
# P6 · AI 推荐 - 整体架构
# ═══════════════════════════════════════
s = prs.slides.add_slide(prs.slide_layouts[6])
slide_title(s, "AI 智能推荐 · 整体架构", "7 阶段 Pipeline — 从自然语言到精准推荐")

# 大流程图 - 横排
stages = [
    ("1", "意图分析", ACCENT),
    ("2", "状态合并", ACCENT3),
    ("3", "候选召回", ACCENT2),
    ("4", "多维评分", ACCENT4),
    ("5", "多样性采样", PURPLE),
    ("6", "LLM 重排序", TEAL),
    ("7", "持久化响应", RGBColor(0x79, 0x55, 0x48)),
]
for i, (num, label, clr) in enumerate(stages):
    x = Inches(0.3) + i * Inches(1.85)
    add_shape(s, x, Inches(1.5), Inches(1.6), Inches(0.7), clr, radius=0.08)
    add_text(s, x, Inches(1.53), Inches(1.6), Inches(0.3), f"Stage {num}", font_size=10, color=WHITE, alignment=PP_ALIGN.CENTER)
    add_text(s, x, Inches(1.83), Inches(1.6), Inches(0.3), label, font_size=13, color=WHITE, bold=True, alignment=PP_ALIGN.CENTER)
    if i < 6:
        add_flow_arrow(s, x + Inches(1.63), Inches(1.72), Inches(0.18))

# 详细说明 - 左右两列
add_text(s, Inches(0.8), Inches(2.5), Inches(6), Inches(0.3), "前三阶段：理解用户意图 & 召回候选", font_size=15, color=BLACK, bold=True)
add_shape(s, Inches(0.5), Inches(2.9), Inches(6.0), Inches(4.3), CARD_BG, line_color=ACCENT, radius=0.02)
add_rect(s, Inches(0.5), Inches(2.9), Inches(6.0), Pt(4), ACCENT)
add_multiline(s, Inches(0.7), Inches(3.05), Inches(5.6), Inches(4.0), [
    ("Stage 1  意图分析", ACCENT, True),
    ("  DeepSeek LLM (temp=0) 从自然语言提取结构化意图", GRAY),
    ("  输出: minPrice / maxPrice / dietaryExclusions / tasteHints", GRAY),
    ("  foodTerms / spiceConstraint / semanticQueryText", GRAY),
    ("  semanticQueryText 是关键: 将口语转为紧凑检索词", GRAY),
    ('  例: "胃不舒服" -> "清淡 养胃 易消化 热汤"', GRAY),
    ("  规则解析器兜底: 正则匹配价格/口味/忌口关键词", GRAY),
    ("", GRAY),
    ("Stage 2  状态合并", ACCENT3, True),
    ("  ConversationIntentMerger: 合并对话历史累积状态", GRAY),
    ("  UserPreferenceMerger: 融合用户长期偏好标签", GRAY),
    ("", GRAY),
    ("Stage 3  候选召回", ACCENT2, True),
    ("  优先级: 保护菜品(显式提及) > 向量召回 > SQL 填充", GRAY),
    ("  向量路径: semanticQueryText -> DashScope Embedding -> Qdrant Top-K", GRAY),
    ("  SQL 路径: 硬约束过滤(价格/忌口/商家/食堂)", GRAY),
    ("  自动降级: Qdrant 不可用时 fallbackToSqlOnFailure=true", GRAY),
], font_size=11, line_spacing=1.35)

add_text(s, Inches(7.0), Inches(2.5), Inches(6), Inches(0.3), "后四阶段：评分·采样·排序·持久化", font_size=15, color=BLACK, bold=True)
add_shape(s, Inches(6.8), Inches(2.9), Inches(6.0), Inches(4.3), CARD_BG, line_color=ACCENT3, radius=0.02)
add_rect(s, Inches(6.8), Inches(2.9), Inches(6.0), Pt(4), ACCENT3)
add_multiline(s, Inches(7.0), Inches(3.05), Inches(5.6), Inches(4.0), [
    ("Stage 4  多维评分", ACCENT4, True),
    ("  softScore = 偏好匹配(0.35) + 品质(0.20) + 热度(0.15)", GRAY),
    ("            + 价格适配(0.10) + 新鲜度(0.10) + 向量相似度(0.10)", GRAY),
    ("", GRAY),
    ("Stage 5  多样性采样", PURPLE, True),
    ("  DiversitySampler 选取品类多样的子集，避免推荐过于集中", GRAY),
    ("", GRAY),
    ("Stage 6  LLM 重排序", TEAL, True),
    ("  DeepSeek (temp=0.2) 对候选菜品做最终排序", GRAY),
    ("  ASK 模式: 信息不足时追问澄清", GRAY),
    ("  RECOMMEND 模式: 返回排序后的推荐列表 + 每道菜理由", GRAY),
    ("  同时生成用户记忆更新(长期/短期/对话摘要)", GRAY),
    ("  降级: LocalRecommendationReranker 按 softScore 排序", GRAY),
    ("", GRAY),
    ("Stage 7  持久化 & 响应", RGBColor(0x79, 0x55, 0x48), True),
    ("  对话存 MongoDB (最多 30 条)，用户画像更新", GRAY),
    ("  返回: 推荐列表·理由·对话ID·记忆字段·向量诊断信息", GRAY),
], font_size=11, line_spacing=1.35)


# ═══════════════════════════════════════
# P7 · AI 推荐 - 向量检索 & Embedding
# ═══════════════════════════════════════
s = prs.slides.add_slide(prs.slide_layouts[6])
slide_title(s, "AI 推荐 · 向量检索 & Embedding", "Qdrant + DashScope — 语义级菜品匹配")

add_text(s, Inches(0.8), Inches(1.5), Inches(5), Inches(0.35), "菜品向量化流程", font_size=16, color=BLACK, bold=True)
vector_flow = [
    ("1. 文本组装", "DishVectorTextBuilder\n拼接结构化中文文本:\n菜品名 / 分类 / 描述 / �标签", ACCENT),
    ("2. 向量编码", "AliyunEmbeddingClient\nDashScope text-embedding-v4\n1024 维余弦向量", ACCENT3),
    ("3. 存入 Qdrant", "QdrantDishVectorStore\n批量 UPSERT\n携带元数据 payload", ACCENT2),
    ("4. 语义检索", "查询文本 -> Embedding\n余弦相似度 Top-K\n支持 dishId 集合过滤", ACCENT4),
]
for i, (title, desc, clr) in enumerate(vector_flow):
    x = Inches(0.5) + i * Inches(3.15)
    add_shape(s, x, Inches(2.0), Inches(2.9), Inches(2.2), CARD_BG, line_color=clr, radius=0.03)
    add_rect(s, x, Inches(2.0), Inches(2.9), Pt(4), clr)
    add_text(s, x + Inches(0.15), Inches(2.15), Inches(2.6), Inches(0.3), title, font_size=14, color=clr, bold=True)
    add_text(s, x + Inches(0.15), Inches(2.5), Inches(2.6), Inches(1.5), desc, font_size=12, color=GRAY)
    if i < 3:
        add_flow_arrow(s, x + Inches(2.95), Inches(2.9), Inches(0.15))

# Qdrant 数据模型
add_shape(s, Inches(0.5), Inches(4.5), Inches(5.8), Inches(2.7), RGBColor(0xF5, 0xF5, 0xF5), radius=0.02)
add_text(s, Inches(0.7), Inches(4.6), Inches(5.4), Inches(0.3), "Qdrant 数据模型", font_size=14, color=BLACK, bold=True)
add_multiline(s, Inches(0.7), Inches(5.0), Inches(5.4), Inches(2.0), [
    ("Collection: eatnow_dishes", BLACK, True),
    ("维度: 1024  |  距离度量: Cosine", GRAY),
    ("", GRAY),
    ("Payload 字段:", BLACK, True),
    ("  dishId / categoryId / dishName / categoryName / tags / vectorText", GRAY),
    ("", GRAY),
    ("检索时可传入 allowedIds 做预过滤，与 SQL 硬约束联动", GRAY),
], font_size=12, line_spacing=1.5)

# 同步策略
add_shape(s, Inches(6.6), Inches(4.5), Inches(6.2), Inches(2.7), RGBColor(0xE3, 0xF2, 0xFD), radius=0.02)
add_text(s, Inches(6.8), Inches(4.6), Inches(5.8), Inches(0.3), "同步策略", font_size=14, color=ACCENT3, bold=True)
add_multiline(s, Inches(6.8), Inches(5.0), Inches(5.8), Inches(2.0), [
    ("全量重建:", BLACK, True),
    ("  遍历可索引菜品 -> 批量编码 (batch=16) -> Qdrant UPSERT", GRAY),
    ("  删除不可索引菜品的向量，单菜品失败自动跳过不阻塞", GRAY),
    ("", GRAY),
    ("增量同步:", BLACK, True),
    ("  菜品状态变更(上架/下架/编辑)时自动触发单条同步", GRAY),
    ("", GRAY),
    ("管理后台可手动触发全量重建并查看 indexed/failed/deleted 统计", GRAY),
], font_size=12, line_spacing=1.5)


# ═══════════════════════════════════════
# P8 · AI 推荐 - 降级策略 & 用户画像
# ═══════════════════════════════════════
s = prs.slides.add_slide(prs.slide_layouts[6])
slide_title(s, "AI 推荐 · 降级策略 & 用户画像", "高可用设计 — 任何外部依赖故障系统仍可运行")

add_text(s, Inches(0.8), Inches(1.5), Inches(5), Inches(0.35), "四层降级策略", font_size=16, color=BLACK, bold=True)
fallbacks = [
    ("LLM 意图分析", "失败时", "规则解析器兜底", "正则匹配价格/口味/忌口/辣度关键词，提取 foodTerms", ACCENT),
    ("LLM 重排序", "失败时", "本地排序器兜底", "LocalRecommendationReranker 按 softScore 排序 + 品类去重", ACCENT3),
    ("Qdrant 向量检索", "不可用时", "SQL 候选召回", "按评分/热度排序填充候选列表 (fallbackToSqlOnFailure=true)", ACCENT2),
    ("MongoDB", "不可用时", "仅用 MySQL", "会话不持久化，用户画像从 MySQL 实时构建，功能不降级", ACCENT4),
]
for i, (trigger, cond, action, desc, clr) in enumerate(fallbacks):
    y = Inches(2.0) + i * Inches(1.2)
    add_shape(s, Inches(0.5), y, Inches(12.3), Inches(1.0), CARD_BG, line_color=clr, radius=0.02)
    add_rect(s, Inches(0.5), y, Pt(5), Inches(1.0), clr)
    add_text(s, Inches(0.8), y + Inches(0.08), Inches(2.2), Inches(0.25), trigger, font_size=13, color=clr, bold=True)
    add_text(s, Inches(3.0), y + Inches(0.08), Inches(1.0), Inches(0.25), cond, font_size=12, color=GRAY)
    add_text(s, Inches(4.0), y + Inches(0.08), Inches(2.0), Inches(0.25), action, font_size=13, color=BLACK, bold=True)
    add_text(s, Inches(0.8), y + Inches(0.45), Inches(11.5), Inches(0.45), desc, font_size=11, color=GRAY)

# 用户画像
add_text(s, Inches(0.8), Inches(6.1), Inches(5), Inches(0.35), "用户画像系统", font_size=16, color=BLACK, bold=True)
add_shape(s, Inches(0.5), Inches(6.5), Inches(12.3), Inches(0.8), RGBColor(0xE8, 0xF5, 0xE9), radius=0.02)
add_multiline(s, Inches(0.7), Inches(6.55), Inches(11.8), Inches(0.7), [
    ("信号采集: 收藏 / 吃过的 / 高评分 / 口味标签 / 食堂偏好 / 平均消费  ->  构建 tag/category/canteen 权重 + 避免标签 + 均价", GRAY),
    ("缓存: MongoDB llm_user_profiles (TTL 60min)  |  记忆: LLM 生成长期记忆 + 短期记忆，跨会话持续学习，推荐越用越准", GRAY),
], font_size=12, line_spacing=1.6)


# ═══════════════════════════════════════
# P9 · 数据库设计 - MySQL 主库
# ═══════════════════════════════════════
s = prs.slides.add_slide(prs.slide_layouts[6])
slide_title(s, "数据库设计 · MySQL 主库", "30+ 张表，覆盖全部核心业务")

groups = [
    ("用户与认证", "sys_user  /  sys_role  /  sys_user_role\nstudent_profile\n统一用户表 + RBAC 角色", ACCENT),
    ("校园层级", "school -> campus -> canteen -> stall\n四级层次结构\n支持食堂·独立店铺·档口", ACCENT3),
    ("商家体系", "merchant (含 apply_status)\nmerchant_settlement_account\nmerchant_settlement_ledger\nmerchant_recommendation", ACCENT2),
    ("菜品目录", "dish  /  category  /  tag\ndish_tag  /  dish_image\n多维评分: taste / portion / value", ACCENT4),
    ("订单支付", "meal_order  /  user_coupon\n状态机: WAITING_PAY -> PREPARING -> COMPLETED\n快照设计: 下单时冻结菜品/商家/食堂信息", PURPLE),
    ("抽签系统", "lottery_rule  /  lottery_pool\nlottery_record  /  lottery_candidate\n统一池(菜品+帖子) + 加权随机", RGBColor(0x79, 0x55, 0x48)),
    ("优惠券", "coupon_template  /  coupon_draw_pool\nuser_coupon  /  point_account  /  point_ledger\n模板->发券->使用->核销全链路", TEAL),
    ("社交互动", "student_post  /  review\nfavorite  /  eat_list  /  feedback\n图文社区 + 多维评价 + 收藏夹", RGBColor(0x60, 0x7D, 0x8B)),
]
for i, (title, tables, clr) in enumerate(groups):
    col = i % 4
    row = i // 4
    x = Inches(0.5) + col * Inches(3.15)
    y = Inches(1.5) + row * Inches(2.85)
    add_shape(s, x, y, Inches(2.95), Inches(2.6), CARD_BG, line_color=clr, radius=0.03)
    add_rect(s, x, y, Inches(2.95), Pt(4), clr)
    add_text(s, x + Inches(0.12), y + Inches(0.1), Inches(2.7), Inches(0.3), title, font_size=13, color=clr, bold=True)
    add_text(s, x + Inches(0.12), y + Inches(0.45), Inches(2.7), Inches(2.0), tables, font_size=10, color=GRAY)


# ═══════════════════════════════════════
# P10 · 数据库设计 - MongoDB + RustFS
# ═══════════════════════════════════════
s = prs.slides.add_slide(prs.slide_layouts[6])
slide_title(s, "数据库设计 · MongoDB & RustFS", "文档数据库存 AI 状态 · 对象存储存图片资源")

# MongoDB
add_text(s, Inches(0.8), Inches(1.5), Inches(6), Inches(0.35), "MongoDB — AI 推荐状态存储", font_size=16, color=BLACK, bold=True)
add_text(s, Inches(0.8), Inches(1.85), Inches(11), Inches(0.3),
         "数据库: eatnow_llm  |  与 MySQL 解耦，AI 模块独立演进，MongoDB 不可用时自动降级",
         font_size=12, color=GRAY)

mongo_cols = [
    ("llm_recommendation_conversations", "AI 对话历史",
     "每个会话最多 30 条消息\n存储 role / content / timestamp\n按 conversationId 索引\n支持多轮对话上下文传递\n用户发送 /clean 命令可清除会话",
     ACCENT3),
    ("llm_user_profiles", "用户画像缓存",
     "从 MySQL 信号实时构建\ntag/category/canteen 权重\n避免标签 + 平均消费\nTTL 60 分钟自动过期\nLLM 生成的长期/短期记忆\n跨会话持续积累",
     ACCENT2),
    ("merchant_daily_reports", "商家经营报告",
     "LLM 生成的每日经营洞察\n基于当日订单·营收·评价数据\n商家端 AI 分析功能使用",
     ACCENT4),
]
for i, (col, title, desc, clr) in enumerate(mongo_cols):
    x = Inches(0.5) + i * Inches(4.2)
    add_shape(s, x, Inches(2.25), Inches(3.95), Inches(3.2), CARD_BG, line_color=clr, radius=0.03)
    add_rect(s, x, Inches(2.25), Inches(3.95), Pt(4), clr)
    add_text(s, x + Inches(0.15), Inches(2.4), Inches(3.6), Inches(0.25), col, font_size=11, color=clr, bold=True)
    add_text(s, x + Inches(0.15), Inches(2.7), Inches(3.6), Inches(0.25), title, font_size=13, color=BLACK, bold=True)
    add_text(s, x + Inches(0.15), Inches(3.05), Inches(3.6), Inches(2.2), desc, font_size=11, color=GRAY)

# RustFS
add_text(s, Inches(0.8), Inches(5.7), Inches(6), Inches(0.35), "RustFS — 图片资源存储", font_size=16, color=BLACK, bold=True)
add_text(s, Inches(0.8), Inches(6.05), Inches(11), Inches(0.3),
         "S3 兼容对象存储  |  存储菜品图片、社区帖子图片、评价图片等静态资源  |  通过 URL 直接访问",
         font_size=12, color=GRAY)
add_shape(s, Inches(0.5), Inches(6.4), Inches(12.3), Inches(0.9), CARD_BG, line_color=ACCENT4, radius=0.02)
add_rect(s, Inches(0.5), Inches(6.4), Pt(5), Inches(0.9), ACCENT4)
add_multiline(s, Inches(0.8), Inches(6.45), Inches(11.5), Inches(0.8), [
    ("上传流程: 小程序/Web -> 后端 uploadImage() -> RustFS 存储 -> 返回访问 URL -> 存入 MySQL dish_image / post_image 表", GRAY),
    ("前端通过 utils/request.js 的 assetUrl() 将相对路径解析为完整 URL，支持外部 URL 和 /uploads 路径", GRAY),
], font_size=12, line_spacing=1.6)


# ═══════════════════════════════════════
# P11 · 订单 & 结算
# ═══════════════════════════════════════
s = prs.slides.add_slide(prs.slide_layouts[6])
slide_title(s, "订单 & 结算流程", "从下单到商家入账的完整链路")

add_text(s, Inches(0.8), Inches(1.5), Inches(5), Inches(0.35), "订单状态机", font_size=16, color=BLACK, bold=True)
for i, (label, clr) in enumerate([
    ("待支付\nWAITING_PAY", ACCENT4), ("制作中\nPREPARING", ACCENT3),
    ("已完成\nCOMPLETED", ACCENT2), ("已取消\nCANCELLED", GRAY),
]):
    x = Inches(0.8) + i * Inches(3.0)
    add_shape(s, x, Inches(2.0), Inches(2.2), Inches(1.0), clr, radius=0.05)
    add_text(s, x, Inches(2.05), Inches(2.2), Inches(0.9), label, font_size=14, color=WHITE, bold=True, alignment=PP_ALIGN.CENTER)
    if i < 2:
        add_flow_arrow(s, x + Inches(2.25), Inches(2.35), Inches(0.15))

add_text(s, Inches(0.8), Inches(3.3), Inches(5), Inches(0.35), "下单流程", font_size=16, color=BLACK, bold=True)
for i, (title, desc) in enumerate([
    ("1. 预览", "计算价格\n应用优惠券\n显示折扣明细"),
    ("2. 创建", "快照菜品/商家信息\n扣减优惠券\n生成订单号"),
    ("3. 支付", "微信支付/模拟支付\n生成取餐号\n状态->制作中"),
    ("4. 完成", "触发商家结算\n更新统计指标\n订单归档"),
    ("5. 取消", "仅限待支付状态\n释放优惠券\n恢复库存"),
]):
    x = Inches(0.8) + i * Inches(2.45)
    add_shape(s, x, Inches(3.75), Inches(2.2), Inches(1.5), CARD_BG, line_color=RGBColor(0xE0, 0xE0, 0xE0), radius=0.03)
    add_text(s, x + Inches(0.1), Inches(3.8), Inches(2.0), Inches(0.3), title, font_size=13, color=ACCENT, bold=True, alignment=PP_ALIGN.CENTER)
    add_text(s, x + Inches(0.1), Inches(4.15), Inches(2.0), Inches(1.0), desc, font_size=11, color=GRAY, alignment=PP_ALIGN.CENTER)
    if i < 4:
        add_flow_arrow(s, x + Inches(2.25), Inches(4.35), Inches(0.15))

add_text(s, Inches(0.8), Inches(5.5), Inches(5), Inches(0.35), "商家结算（幂等设计）", font_size=16, color=BLACK, bold=True)
for i, (title, desc, clr) in enumerate([
    ("路径一：订单完成", "settleCompletedOrder()\n幂等检查: 跳过已有流水\n原子更新余额 + 插入流水", ACCENT2),
    ("路径二：微信回调", "processWechatNotification()\n正则提取备注中的订单号\n未匹配则记为直接入账", ACCENT3),
    ("设计要点", "SQL 条件更新保证幂等\nbalance_after 余额快照\n自动创建结算账户\n重复交易自动修正", ACCENT4),
]):
    x = Inches(0.8) + i * Inches(4.1)
    add_shape(s, x, Inches(5.95), Inches(3.8), Inches(1.3), CARD_BG, line_color=clr, radius=0.03)
    add_rect(s, x, Inches(5.95), Pt(4), Inches(1.3), clr)
    add_text(s, x + Inches(0.15), Inches(6.0), Inches(3.5), Inches(0.25), title, font_size=13, color=clr, bold=True)
    add_text(s, x + Inches(0.15), Inches(6.3), Inches(3.5), Inches(0.85), desc, font_size=11, color=GRAY)


# ═══════════════════════════════════════
# P12 · 安全 & 认证
# ═══════════════════════════════════════
s = prs.slides.add_slide(prs.slide_layouts[6])
slide_title(s, "安全 & 认证设计", "JWT 无状态认证 · 多角色授权 · 多端登录支持")

add_text(s, Inches(0.8), Inches(1.5), Inches(5), Inches(0.35), "JWT 认证流程", font_size=16, color=BLACK, bold=True)
for i, (title, desc, clr) in enumerate([
    ("登录", "微信OAuth / 密码验证身份", ACCENT),
    ("签发 Token", "Access 120min / Refresh 7d\nHMAC-SHA 签名", ACCENT3),
    ("请求鉴权", "JwtAuthenticationFilter\n提取 Bearer Token\n检查黑名单", ACCENT2),
    ("授权", "SecurityConfig\nSTUDENT / MERCHANT / ADMIN\nURL + 方法级控制", ACCENT4),
]):
    x = Inches(0.5) + i * Inches(3.15)
    add_shape(s, x, Inches(2.0), Inches(2.9), Inches(1.4), CARD_BG, line_color=clr, radius=0.03)
    add_rect(s, x, Inches(2.0), Inches(2.9), Pt(4), clr)
    add_text(s, x + Inches(0.1), Inches(2.15), Inches(2.7), Inches(0.3), title, font_size=14, color=clr, bold=True)
    add_text(s, x + Inches(0.1), Inches(2.5), Inches(2.7), Inches(0.8), desc, font_size=12, color=GRAY)
    if i < 3:
        add_flow_arrow(s, x + Inches(2.95), Inches(2.5), Inches(0.15))

add_text(s, Inches(0.8), Inches(3.7), Inches(5), Inches(0.35), "三种登录方式", font_size=16, color=BLACK, bold=True)
for i, (title, desc, clr) in enumerate([
    ("微信小程序登录", "uni.login() 获取 code\n后端调微信 API 换 openid\n自动创建用户 + 分配角色", ACCENT),
    ("账号密码登录", "BCrypt 密码加密\n注册自动创建学生档案\n支持角色升级", ACCENT3),
    ("管理员登录", "独立登录入口\n验证 ADMIN 角色\nWeb 后台专用", ACCENT4),
]):
    x = Inches(0.8) + i * Inches(4.1)
    add_shape(s, x, Inches(4.15), Inches(3.8), Inches(1.4), CARD_BG, line_color=clr, radius=0.03)
    add_rect(s, x, Inches(4.15), Pt(4), Inches(1.4), clr)
    add_text(s, x + Inches(0.15), Inches(4.2), Inches(3.5), Inches(0.3), title, font_size=13, color=clr, bold=True)
    add_text(s, x + Inches(0.15), Inches(4.55), Inches(3.5), Inches(0.9), desc, font_size=12, color=GRAY)

add_text(s, Inches(0.8), Inches(5.8), Inches(5), Inches(0.35), "权限矩阵", font_size=16, color=BLACK, bold=True)
add_shape(s, Inches(0.5), Inches(6.2), Inches(12.3), Inches(1.1), CARD_BG, line_color=RGBColor(0xE0, 0xE0, 0xE0), radius=0.02)
for i, (path, role, desc) in enumerate([
    ("/api/v1/admin/**", "仅 ROLE_ADMIN", "管理后台全部接口"),
    ("/api/v1/merchant/**", "ROLE_MERCHANT", "商家端操作接口"),
    ("/api/v1/student/**", "ROLE_STUDENT", "学生端操作接口"),
    ("公开 GET 接口", "无需认证", "食堂/菜品/排行等公开信息"),
]):
    y = Inches(6.3) + i * Inches(0.22)
    add_text(s, Inches(0.8), y, Inches(3.5), Inches(0.2), path, font_size=10, color=BLACK, bold=True)
    add_text(s, Inches(4.5), y, Inches(2.5), Inches(0.2), role, font_size=10, color=ACCENT2)
    add_text(s, Inches(7.0), y, Inches(4), Inches(0.2), desc, font_size=10, color=GRAY)


# ═══════════════════════════════════════
# P13 · 项目亮点总结
# ═══════════════════════════════════════
s = prs.slides.add_slide(prs.slide_layouts[6])
slide_title(s, "项目亮点总结", "技术深度 x 产品创新 x 工程质量")

highlights = [
    ("AI 深度集成", "7 阶段推荐流水线\nLLM 意图分析 + 向量语义检索\n多维加权评分 + LLM 重排序\n全程 4 层降级兜底", ACCENT3),
    ("高可用设计", "LLM / Qdrant / MongoDB\n任一外部依赖故障\n系统仍可正常运行\n用户体验无感知降级", ACCENT2),
    ("游戏化运营", "盲盒抽签 + 优惠券 + 积分\n加权随机保证公平性\n动画开箱提升体验\n社区内容注入抽签池", ACCENT),
    ("数据驱动", "运营仪表盘 · 六大排行榜\n多维评分体系(口味/份量/性价比)\n商家 AI 经营分析\n用户画像持续学习", ACCENT4),
    ("安全可靠", "JWT 无状态认证\n三种登录方式 · 角色授权\n幂等结算 · 快照防篡改\n订单号唯一生成", PURPLE),
    ("架构清晰", "17 个领域模块 · 分层架构\n策略模式(可插拔降级)\nMySQL + MongoDB + RustFS\n可扩展 · 可维护", TEAL),
]
for i, (title, desc, clr) in enumerate(highlights):
    col = i % 3
    row = i // 3
    x = Inches(0.5) + col * Inches(4.2)
    y = Inches(1.5) + row * Inches(2.8)
    add_shape(s, x, y, Inches(3.9), Inches(2.5), CARD_BG, line_color=clr, radius=0.03)
    add_rect(s, x, y, Inches(3.9), Pt(5), clr)
    add_text(s, x + Inches(0.2), y + Inches(0.2), Inches(3.5), Inches(0.35), title, font_size=18, color=clr, bold=True)
    add_text(s, x + Inches(0.2), y + Inches(0.65), Inches(3.5), Inches(1.7), desc, font_size=13, color=GRAY)


# ═══════════════════════════════════════
# P14 · 结尾
# ═══════════════════════════════════════
s = prs.slides.add_slide(prs.slide_layouts[6])
add_bg(s, DARK_BG)
add_text(s, Inches(1), Inches(2.5), Inches(11), Inches(1.0),
         "Thank You", font_size=50, color=WHITE, bold=True, alignment=PP_ALIGN.CENTER)
add_text(s, Inches(1), Inches(3.5), Inches(11), Inches(0.6),
         "EatNow — 校园餐饮智能平台", font_size=24, color=ACCENT, alignment=PP_ALIGN.CENTER)
add_text(s, Inches(1), Inches(4.3), Inches(11), Inches(0.5),
         "Spring Boot  ·  Vue 3  ·  uni-app  ·  MySQL  ·  MongoDB  ·  Qdrant  ·  RustFS  ·  DeepSeek",
         font_size=14, color=RGBColor(0x80, 0x80, 0xA0), alignment=PP_ALIGN.CENTER)

# 保存
output_path = r"d:\Java_study\EatNow\EatNow_项目介绍.pptx"
prs.save(output_path)
print(f"PPT saved: {output_path}")
