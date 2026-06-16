-- 20 条中文菜品完整种子数据。
-- 依赖 database/07_student_browse_seed.sql 中已有的商家、档口和食堂数据。

SET NAMES utf8mb4;
USE eatnow;

INSERT INTO category (name, type, sort_order, status)
VALUES
  ('盖饭', 'DISH', 11, 'ACTIVE'),
  ('轻食', 'DISH', 12, 'ACTIVE'),
  ('烧烤套餐', 'DISH', 13, 'ACTIVE')
ON DUPLICATE KEY UPDATE
  sort_order = VALUES(sort_order),
  status = VALUES(status),
  updated_at = CURRENT_TIMESTAMP;

INSERT INTO tag (name, type, sort_order, status)
VALUES
  ('微辣', 'TASTE', 21, 'ACTIVE'),
  ('酸甜', 'TASTE', 22, 'ACTIVE'),
  ('酱香', 'TASTE', 23, 'ACTIVE'),
  ('番茄浓郁', 'TASTE', 24, 'ACTIVE'),
  ('蒜香', 'TASTE', 25, 'ACTIVE'),
  ('蜜汁', 'TASTE', 26, 'ACTIVE'),
  ('孜然香', 'TASTE', 27, 'ACTIVE'),
  ('清爽', 'TASTE', 28, 'ACTIVE'),
  ('黑椒', 'TASTE', 29, 'ACTIVE'),
  ('芝麻香', 'TASTE', 30, 'ACTIVE'),
  ('照烧风味', 'TASTE', 31, 'ACTIVE'),
  ('咸香', 'TASTE', 32, 'ACTIVE'),
  ('豆腐', 'INGREDIENT', 41, 'ACTIVE'),
  ('鸡肉', 'INGREDIENT', 42, 'ACTIVE'),
  ('牛肉', 'INGREDIENT', 43, 'ACTIVE'),
  ('猪肉', 'INGREDIENT', 44, 'ACTIVE'),
  ('茄子', 'INGREDIENT', 45, 'ACTIVE'),
  ('牛油果', 'INGREDIENT', 46, 'ACTIVE'),
  ('三文鱼', 'INGREDIENT', 47, 'ACTIVE'),
  ('鲜虾', 'INGREDIENT', 48, 'ACTIVE'),
  ('藜麦', 'INGREDIENT', 49, 'ACTIVE'),
  ('金枪鱼', 'INGREDIENT', 50, 'ACTIVE'),
  ('南瓜', 'INGREDIENT', 51, 'ACTIVE'),
  ('叉烧', 'INGREDIENT', 52, 'ACTIVE'),
  ('鸭腿', 'INGREDIENT', 53, 'ACTIVE'),
  ('羊肉', 'INGREDIENT', 54, 'ACTIVE'),
  ('烤肠', 'INGREDIENT', 55, 'ACTIVE'),
  ('鸡翅', 'INGREDIENT', 56, 'ACTIVE'),
  ('排骨', 'INGREDIENT', 57, 'ACTIVE'),
  ('糙米', 'INGREDIENT', 58, 'ACTIVE'),
  ('管饱', 'FEATURE', 61, 'ACTIVE'),
  ('低脂', 'FEATURE', 62, 'ACTIVE'),
  ('高蛋白', 'FEATURE', 63, 'ACTIVE'),
  ('招牌', 'FEATURE', 64, 'ACTIVE'),
  ('素菜友好', 'FEATURE', 65, 'ACTIVE'),
  ('大份量', 'FEATURE', 66, 'ACTIVE'),
  ('性价比高', 'FEATURE', 67, 'ACTIVE'),
  ('不油腻', 'FEATURE', 68, 'ACTIVE'),
  ('午餐优选', 'SCENE', 81, 'ACTIVE'),
  ('晚餐优选', 'SCENE', 82, 'ACTIVE'),
  ('健身餐', 'SCENE', 83, 'ACTIVE'),
  ('快速简餐', 'SCENE', 84, 'ACTIVE'),
  ('下饭首选', 'SCENE', 85, 'ACTIVE'),
  ('红烧', 'COOKING', 101, 'ACTIVE'),
  ('快炒', 'COOKING', 102, 'ACTIVE'),
  ('烤制', 'COOKING', 103, 'ACTIVE'),
  ('香煎', 'COOKING', 104, 'ACTIVE'),
  ('慢炖', 'COOKING', 105, 'ACTIVE'),
  ('凉拌', 'COOKING', 106, 'ACTIVE')
ON DUPLICATE KEY UPDATE
  sort_order = VALUES(sort_order),
  status = VALUES(status),
  updated_at = CURRENT_TIMESTAMP;

INSERT INTO dish (
  merchant_id, canteen_id, stall_id, category_id, name, description, price, cover_image_url,
  average_score, taste_score, portion_score, value_score, status, is_join_lottery,
  view_count, favorite_count, review_count
)
SELECT
  m.id,
  c.id,
  s.id,
  cg.id,
  seed.name,
  seed.description,
  seed.price,
  '',
  seed.average_score,
  seed.taste_score,
  seed.portion_score,
  seed.value_score,
  seed.status,
  seed.is_join_lottery,
  seed.view_count,
  seed.favorite_count,
  seed.review_count
FROM (
  SELECT '川味小炒' merchant_name, '盖饭' category_name, '麻婆豆腐盖饭' name, '嫩豆腐搭配肉末和微辣麻婆酱汁，配米饭和时蔬' description, 12.00 price, 4.62 average_score, 4.70 taste_score, 4.50 portion_score, 4.65 value_score, 'ON_SALE' status, 1 is_join_lottery, 238 view_count, 54 favorite_count, 25 review_count
  UNION ALL SELECT '川味小炒', '盖饭', '宫保鸡丁盖饭', '鸡丁、花生和蔬菜用酸甜微辣酱汁快炒，搭配热米饭', 15.00, 4.76, 4.82, 4.68, 4.70, 'ON_SALE', 1, 412, 96, 44
  UNION ALL SELECT '川味小炒', '盖饭', '番茄牛腩盖饭', '慢炖牛腩配浓郁番茄汤汁，搭配青菜和米饭', 18.00, 4.58, 4.62, 4.55, 4.50, 'ON_SALE', 1, 305, 69, 31
  UNION ALL SELECT '川味小炒', '盖饭', '鱼香肉丝盖饭', '经典鱼香味肉丝，酸甜微辣，配木耳胡萝卜和米饭', 14.00, 4.49, 4.56, 4.42, 4.48, 'ON_SALE', 1, 286, 61, 27
  UNION ALL SELECT '川味小炒', '盖饭', '小酥肉盖饭', '金黄小酥肉配包菜、煎蛋和秘制酱汁，口感酥香', 16.50, 4.64, 4.70, 4.66, 4.54, 'ON_SALE', 1, 356, 82, 37
  UNION ALL SELECT '川味小炒', '盖饭', '回锅肉盖饭', '五花肉搭配蒜苗和豆瓣酱回锅爆炒，香辣下饭', 15.50, 4.53, 4.60, 4.58, 4.42, 'SOLD_OUT', 1, 198, 45, 18
  UNION ALL SELECT '川味小炒', '盖饭', '红烧茄子盖饭', '软糯茄子配蒜香红烧汁，搭配米饭和爽口小菜', 11.50, 4.38, 4.40, 4.30, 4.55, 'ON_SALE', 1, 175, 38, 16
  UNION ALL SELECT '能量轻食', '轻食', '牛油果鸡胸能量碗', '香煎鸡胸、牛油果、玉米和糙米，搭配酸奶酱', 24.00, 4.66, 4.60, 4.48, 4.38, 'ON_SALE', 1, 264, 71, 29
  UNION ALL SELECT '能量轻食', '轻食', '照烧三文鱼轻食碗', '煎三文鱼配西兰花、糙米和照烧汁，清爽不油腻', 28.00, 4.72, 4.78, 4.42, 4.20, 'ON_SALE', 1, 332, 88, 35
  UNION ALL SELECT '能量轻食', '轻食', '鲜虾藜麦轻食碗', '鲜虾、藜麦、小番茄和黄瓜，搭配柠檬油醋汁', 26.00, 4.57, 4.52, 4.36, 4.32, 'ON_SALE', 1, 221, 59, 23
  UNION ALL SELECT '能量轻食', '轻食', '豆腐蔬菜轻食碗', '煎豆腐、混合蔬菜、糙米和芝麻酱，适合清淡口味', 19.00, 4.44, 4.38, 4.35, 4.60, 'ON_SALE', 1, 189, 47, 20
  UNION ALL SELECT '能量轻食', '轻食', '金枪鱼玉米沙拉碗', '金枪鱼、甜玉米、生菜和鸡蛋，搭配低脂沙拉酱', 22.00, 4.41, 4.35, 4.28, 4.36, 'SOLD_OUT', 1, 157, 42, 15
  UNION ALL SELECT '能量轻食', '轻食', '鸡肉凯撒轻食碗', '鸡肉条、罗马生菜、鸡蛋和面包丁，搭配凯撒酱', 21.00, 4.50, 4.48, 4.34, 4.42, 'ON_SALE', 1, 204, 51, 19
  UNION ALL SELECT '能量轻食', '轻食', '南瓜鸡肉糙米碗', '烤南瓜、鸡胸肉、糙米和黑椒酱，甜香扎实', 20.00, 4.47, 4.42, 4.40, 4.50, 'ON_SALE', 1, 176, 49, 17
  UNION ALL SELECT '烤肉饭屋', '烧烤套餐', '蜜汁叉烧饭', '蜜汁叉烧配米饭、卤蛋和青菜，甜咸适中', 18.00, 4.60, 4.66, 4.54, 4.45, 'ON_SALE', 1, 295, 67, 26
  UNION ALL SELECT '烤肉饭屋', '烧烤套餐', '脆皮鸭腿饭', '脆皮烤鸭腿搭配酸梅酱、米饭和时蔬', 24.00, 4.68, 4.74, 4.62, 4.30, 'ON_SALE', 1, 348, 91, 34
  UNION ALL SELECT '烤肉饭屋', '烧烤套餐', '蜜汁烤鸡饭', '蜜汁烤鸡配玉米、青菜和米饭，肉质鲜嫩', 19.00, 4.46, 4.50, 4.48, 4.40, 'ON_SALE', 1, 226, 54, 21
  UNION ALL SELECT '烤肉饭屋', '烧烤套餐', '孜然羊肉串饭', '孜然羊肉串配香辣米饭、洋葱和黄瓜小菜', 23.00, 4.55, 4.64, 4.46, 4.22, 'ON_SALE', 1, 241, 63, 24
  UNION ALL SELECT '烤肉饭屋', '烧烤套餐', '烤肠鸡翅双拼饭', '烤肠、鸡翅、卤蛋和米饭组合，搭配秘制烧烤酱', 17.00, 4.32, 4.36, 4.52, 4.44, 'ON_SALE', 1, 183, 39, 14
  UNION ALL SELECT '烤肉饭屋', '烧烤套餐', '蒜香排骨饭', '蒜香烤排骨配米饭、泡菜和蔬菜，香味浓郁', 22.00, 4.63, 4.70, 4.58, 4.35, 'SOLD_OUT', 1, 269, 76, 28
) seed
INNER JOIN merchant m ON m.name = seed.merchant_name
INNER JOIN stall s ON s.id = m.stall_id
INNER JOIN canteen c ON c.id = s.canteen_id
INNER JOIN category cg ON cg.name = seed.category_name AND cg.type = 'DISH'
ON DUPLICATE KEY UPDATE
  category_id = VALUES(category_id),
  description = VALUES(description),
  price = VALUES(price),
  cover_image_url = VALUES(cover_image_url),
  average_score = VALUES(average_score),
  taste_score = VALUES(taste_score),
  portion_score = VALUES(portion_score),
  value_score = VALUES(value_score),
  status = VALUES(status),
  is_join_lottery = VALUES(is_join_lottery),
  view_count = VALUES(view_count),
  favorite_count = VALUES(favorite_count),
  review_count = VALUES(review_count),
  updated_at = CURRENT_TIMESTAMP;

DELETE di
FROM dish_image di
INNER JOIN dish d ON d.id = di.dish_id
INNER JOIN merchant m ON m.id = d.merchant_id
WHERE (m.name, d.name) IN (
  ('川味小炒', '麻婆豆腐盖饭'),
  ('川味小炒', '宫保鸡丁盖饭'),
  ('川味小炒', '番茄牛腩盖饭'),
  ('川味小炒', '鱼香肉丝盖饭'),
  ('川味小炒', '小酥肉盖饭'),
  ('川味小炒', '回锅肉盖饭'),
  ('川味小炒', '红烧茄子盖饭'),
  ('能量轻食', '牛油果鸡胸能量碗'),
  ('能量轻食', '照烧三文鱼轻食碗'),
  ('能量轻食', '鲜虾藜麦轻食碗'),
  ('能量轻食', '豆腐蔬菜轻食碗'),
  ('能量轻食', '金枪鱼玉米沙拉碗'),
  ('能量轻食', '鸡肉凯撒轻食碗'),
  ('能量轻食', '南瓜鸡肉糙米碗'),
  ('烤肉饭屋', '蜜汁叉烧饭'),
  ('烤肉饭屋', '脆皮鸭腿饭'),
  ('烤肉饭屋', '蜜汁烤鸡饭'),
  ('烤肉饭屋', '孜然羊肉串饭'),
  ('烤肉饭屋', '烤肠鸡翅双拼饭'),
  ('烤肉饭屋', '蒜香排骨饭')
);

INSERT INTO dish_image (dish_id, image_url, sort_order, is_cover)
SELECT
  d.id,
  '',
  image_seed.sort_order,
  image_seed.is_cover
FROM (
  SELECT '川味小炒' merchant_name, '麻婆豆腐盖饭' dish_name
  UNION ALL SELECT '川味小炒', '宫保鸡丁盖饭'
  UNION ALL SELECT '川味小炒', '番茄牛腩盖饭'
  UNION ALL SELECT '川味小炒', '鱼香肉丝盖饭'
  UNION ALL SELECT '川味小炒', '小酥肉盖饭'
  UNION ALL SELECT '川味小炒', '回锅肉盖饭'
  UNION ALL SELECT '川味小炒', '红烧茄子盖饭'
  UNION ALL SELECT '能量轻食', '牛油果鸡胸能量碗'
  UNION ALL SELECT '能量轻食', '照烧三文鱼轻食碗'
  UNION ALL SELECT '能量轻食', '鲜虾藜麦轻食碗'
  UNION ALL SELECT '能量轻食', '豆腐蔬菜轻食碗'
  UNION ALL SELECT '能量轻食', '金枪鱼玉米沙拉碗'
  UNION ALL SELECT '能量轻食', '鸡肉凯撒轻食碗'
  UNION ALL SELECT '能量轻食', '南瓜鸡肉糙米碗'
  UNION ALL SELECT '烤肉饭屋', '蜜汁叉烧饭'
  UNION ALL SELECT '烤肉饭屋', '脆皮鸭腿饭'
  UNION ALL SELECT '烤肉饭屋', '蜜汁烤鸡饭'
  UNION ALL SELECT '烤肉饭屋', '孜然羊肉串饭'
  UNION ALL SELECT '烤肉饭屋', '烤肠鸡翅双拼饭'
  UNION ALL SELECT '烤肉饭屋', '蒜香排骨饭'
) dish_seed
INNER JOIN merchant m ON m.name = dish_seed.merchant_name
INNER JOIN dish d ON d.merchant_id = m.id AND d.name = dish_seed.dish_name
CROSS JOIN (
  SELECT 1 sort_order, 1 is_cover
  UNION ALL SELECT 2, 0
) image_seed;

DELETE dt
FROM dish_tag dt
INNER JOIN dish d ON d.id = dt.dish_id
INNER JOIN merchant m ON m.id = d.merchant_id
WHERE (m.name, d.name) IN (
  ('川味小炒', '麻婆豆腐盖饭'),
  ('川味小炒', '宫保鸡丁盖饭'),
  ('川味小炒', '番茄牛腩盖饭'),
  ('川味小炒', '鱼香肉丝盖饭'),
  ('川味小炒', '小酥肉盖饭'),
  ('川味小炒', '回锅肉盖饭'),
  ('川味小炒', '红烧茄子盖饭'),
  ('能量轻食', '牛油果鸡胸能量碗'),
  ('能量轻食', '照烧三文鱼轻食碗'),
  ('能量轻食', '鲜虾藜麦轻食碗'),
  ('能量轻食', '豆腐蔬菜轻食碗'),
  ('能量轻食', '金枪鱼玉米沙拉碗'),
  ('能量轻食', '鸡肉凯撒轻食碗'),
  ('能量轻食', '南瓜鸡肉糙米碗'),
  ('烤肉饭屋', '蜜汁叉烧饭'),
  ('烤肉饭屋', '脆皮鸭腿饭'),
  ('烤肉饭屋', '蜜汁烤鸡饭'),
  ('烤肉饭屋', '孜然羊肉串饭'),
  ('烤肉饭屋', '烤肠鸡翅双拼饭'),
  ('烤肉饭屋', '蒜香排骨饭')
);

INSERT INTO dish_tag (dish_id, tag_id)
SELECT d.id, t.id
FROM (
  SELECT '川味小炒' merchant_name, '麻婆豆腐盖饭' dish_name, '微辣' tag_name, 'TASTE' tag_type
  UNION ALL SELECT '川味小炒', '麻婆豆腐盖饭', '豆腐', 'INGREDIENT'
  UNION ALL SELECT '川味小炒', '麻婆豆腐盖饭', '下饭首选', 'SCENE'
  UNION ALL SELECT '川味小炒', '麻婆豆腐盖饭', '快炒', 'COOKING'
  UNION ALL SELECT '川味小炒', '宫保鸡丁盖饭', '酸甜', 'TASTE'
  UNION ALL SELECT '川味小炒', '宫保鸡丁盖饭', '鸡肉', 'INGREDIENT'
  UNION ALL SELECT '川味小炒', '宫保鸡丁盖饭', '午餐优选', 'SCENE'
  UNION ALL SELECT '川味小炒', '宫保鸡丁盖饭', '快炒', 'COOKING'
  UNION ALL SELECT '川味小炒', '番茄牛腩盖饭', '番茄浓郁', 'TASTE'
  UNION ALL SELECT '川味小炒', '番茄牛腩盖饭', '牛肉', 'INGREDIENT'
  UNION ALL SELECT '川味小炒', '番茄牛腩盖饭', '晚餐优选', 'SCENE'
  UNION ALL SELECT '川味小炒', '番茄牛腩盖饭', '慢炖', 'COOKING'
  UNION ALL SELECT '川味小炒', '鱼香肉丝盖饭', '酸甜', 'TASTE'
  UNION ALL SELECT '川味小炒', '鱼香肉丝盖饭', '猪肉', 'INGREDIENT'
  UNION ALL SELECT '川味小炒', '鱼香肉丝盖饭', '下饭首选', 'SCENE'
  UNION ALL SELECT '川味小炒', '鱼香肉丝盖饭', '快炒', 'COOKING'
  UNION ALL SELECT '川味小炒', '小酥肉盖饭', '咸香', 'TASTE'
  UNION ALL SELECT '川味小炒', '小酥肉盖饭', '猪肉', 'INGREDIENT'
  UNION ALL SELECT '川味小炒', '小酥肉盖饭', '管饱', 'FEATURE'
  UNION ALL SELECT '川味小炒', '小酥肉盖饭', '午餐优选', 'SCENE'
  UNION ALL SELECT '川味小炒', '回锅肉盖饭', '微辣', 'TASTE'
  UNION ALL SELECT '川味小炒', '回锅肉盖饭', '猪肉', 'INGREDIENT'
  UNION ALL SELECT '川味小炒', '回锅肉盖饭', '下饭首选', 'SCENE'
  UNION ALL SELECT '川味小炒', '回锅肉盖饭', '快炒', 'COOKING'
  UNION ALL SELECT '川味小炒', '红烧茄子盖饭', '酱香', 'TASTE'
  UNION ALL SELECT '川味小炒', '红烧茄子盖饭', '茄子', 'INGREDIENT'
  UNION ALL SELECT '川味小炒', '红烧茄子盖饭', '素菜友好', 'FEATURE'
  UNION ALL SELECT '川味小炒', '红烧茄子盖饭', '红烧', 'COOKING'
  UNION ALL SELECT '能量轻食', '牛油果鸡胸能量碗', '清爽', 'TASTE'
  UNION ALL SELECT '能量轻食', '牛油果鸡胸能量碗', '鸡肉', 'INGREDIENT'
  UNION ALL SELECT '能量轻食', '牛油果鸡胸能量碗', '牛油果', 'INGREDIENT'
  UNION ALL SELECT '能量轻食', '牛油果鸡胸能量碗', '高蛋白', 'FEATURE'
  UNION ALL SELECT '能量轻食', '牛油果鸡胸能量碗', '健身餐', 'SCENE'
  UNION ALL SELECT '能量轻食', '照烧三文鱼轻食碗', '照烧风味', 'TASTE'
  UNION ALL SELECT '能量轻食', '照烧三文鱼轻食碗', '三文鱼', 'INGREDIENT'
  UNION ALL SELECT '能量轻食', '照烧三文鱼轻食碗', '高蛋白', 'FEATURE'
  UNION ALL SELECT '能量轻食', '照烧三文鱼轻食碗', '健身餐', 'SCENE'
  UNION ALL SELECT '能量轻食', '照烧三文鱼轻食碗', '香煎', 'COOKING'
  UNION ALL SELECT '能量轻食', '鲜虾藜麦轻食碗', '清爽', 'TASTE'
  UNION ALL SELECT '能量轻食', '鲜虾藜麦轻食碗', '鲜虾', 'INGREDIENT'
  UNION ALL SELECT '能量轻食', '鲜虾藜麦轻食碗', '藜麦', 'INGREDIENT'
  UNION ALL SELECT '能量轻食', '鲜虾藜麦轻食碗', '低脂', 'FEATURE'
  UNION ALL SELECT '能量轻食', '鲜虾藜麦轻食碗', '健身餐', 'SCENE'
  UNION ALL SELECT '能量轻食', '豆腐蔬菜轻食碗', '芝麻香', 'TASTE'
  UNION ALL SELECT '能量轻食', '豆腐蔬菜轻食碗', '豆腐', 'INGREDIENT'
  UNION ALL SELECT '能量轻食', '豆腐蔬菜轻食碗', '素菜友好', 'FEATURE'
  UNION ALL SELECT '能量轻食', '豆腐蔬菜轻食碗', '低脂', 'FEATURE'
  UNION ALL SELECT '能量轻食', '豆腐蔬菜轻食碗', '健身餐', 'SCENE'
  UNION ALL SELECT '能量轻食', '金枪鱼玉米沙拉碗', '清爽', 'TASTE'
  UNION ALL SELECT '能量轻食', '金枪鱼玉米沙拉碗', '金枪鱼', 'INGREDIENT'
  UNION ALL SELECT '能量轻食', '金枪鱼玉米沙拉碗', '低脂', 'FEATURE'
  UNION ALL SELECT '能量轻食', '金枪鱼玉米沙拉碗', '快速简餐', 'SCENE'
  UNION ALL SELECT '能量轻食', '金枪鱼玉米沙拉碗', '凉拌', 'COOKING'
  UNION ALL SELECT '能量轻食', '鸡肉凯撒轻食碗', '酱香', 'TASTE'
  UNION ALL SELECT '能量轻食', '鸡肉凯撒轻食碗', '鸡肉', 'INGREDIENT'
  UNION ALL SELECT '能量轻食', '鸡肉凯撒轻食碗', '高蛋白', 'FEATURE'
  UNION ALL SELECT '能量轻食', '鸡肉凯撒轻食碗', '快速简餐', 'SCENE'
  UNION ALL SELECT '能量轻食', '鸡肉凯撒轻食碗', '凉拌', 'COOKING'
  UNION ALL SELECT '能量轻食', '南瓜鸡肉糙米碗', '黑椒', 'TASTE'
  UNION ALL SELECT '能量轻食', '南瓜鸡肉糙米碗', '南瓜', 'INGREDIENT'
  UNION ALL SELECT '能量轻食', '南瓜鸡肉糙米碗', '鸡肉', 'INGREDIENT'
  UNION ALL SELECT '能量轻食', '南瓜鸡肉糙米碗', '糙米', 'INGREDIENT'
  UNION ALL SELECT '能量轻食', '南瓜鸡肉糙米碗', '健身餐', 'SCENE'
  UNION ALL SELECT '能量轻食', '南瓜鸡肉糙米碗', '烤制', 'COOKING'
  UNION ALL SELECT '烤肉饭屋', '蜜汁叉烧饭', '蜜汁', 'TASTE'
  UNION ALL SELECT '烤肉饭屋', '蜜汁叉烧饭', '叉烧', 'INGREDIENT'
  UNION ALL SELECT '烤肉饭屋', '蜜汁叉烧饭', '招牌', 'FEATURE'
  UNION ALL SELECT '烤肉饭屋', '蜜汁叉烧饭', '午餐优选', 'SCENE'
  UNION ALL SELECT '烤肉饭屋', '蜜汁叉烧饭', '烤制', 'COOKING'
  UNION ALL SELECT '烤肉饭屋', '脆皮鸭腿饭', '咸香', 'TASTE'
  UNION ALL SELECT '烤肉饭屋', '脆皮鸭腿饭', '鸭腿', 'INGREDIENT'
  UNION ALL SELECT '烤肉饭屋', '脆皮鸭腿饭', '大份量', 'FEATURE'
  UNION ALL SELECT '烤肉饭屋', '脆皮鸭腿饭', '晚餐优选', 'SCENE'
  UNION ALL SELECT '烤肉饭屋', '脆皮鸭腿饭', '烤制', 'COOKING'
  UNION ALL SELECT '烤肉饭屋', '蜜汁烤鸡饭', '蜜汁', 'TASTE'
  UNION ALL SELECT '烤肉饭屋', '蜜汁烤鸡饭', '鸡肉', 'INGREDIENT'
  UNION ALL SELECT '烤肉饭屋', '蜜汁烤鸡饭', '不油腻', 'FEATURE'
  UNION ALL SELECT '烤肉饭屋', '蜜汁烤鸡饭', '午餐优选', 'SCENE'
  UNION ALL SELECT '烤肉饭屋', '蜜汁烤鸡饭', '烤制', 'COOKING'
  UNION ALL SELECT '烤肉饭屋', '孜然羊肉串饭', '孜然香', 'TASTE'
  UNION ALL SELECT '烤肉饭屋', '孜然羊肉串饭', '羊肉', 'INGREDIENT'
  UNION ALL SELECT '烤肉饭屋', '孜然羊肉串饭', '管饱', 'FEATURE'
  UNION ALL SELECT '烤肉饭屋', '孜然羊肉串饭', '晚餐优选', 'SCENE'
  UNION ALL SELECT '烤肉饭屋', '孜然羊肉串饭', '烤制', 'COOKING'
  UNION ALL SELECT '烤肉饭屋', '烤肠鸡翅双拼饭', '咸香', 'TASTE'
  UNION ALL SELECT '烤肉饭屋', '烤肠鸡翅双拼饭', '烤肠', 'INGREDIENT'
  UNION ALL SELECT '烤肉饭屋', '烤肠鸡翅双拼饭', '鸡翅', 'INGREDIENT'
  UNION ALL SELECT '烤肉饭屋', '烤肠鸡翅双拼饭', '大份量', 'FEATURE'
  UNION ALL SELECT '烤肉饭屋', '烤肠鸡翅双拼饭', '烤制', 'COOKING'
  UNION ALL SELECT '烤肉饭屋', '蒜香排骨饭', '蒜香', 'TASTE'
  UNION ALL SELECT '烤肉饭屋', '蒜香排骨饭', '排骨', 'INGREDIENT'
  UNION ALL SELECT '烤肉饭屋', '蒜香排骨饭', '招牌', 'FEATURE'
  UNION ALL SELECT '烤肉饭屋', '蒜香排骨饭', '晚餐优选', 'SCENE'
  UNION ALL SELECT '烤肉饭屋', '蒜香排骨饭', '烤制', 'COOKING'
) tag_seed
INNER JOIN merchant m ON m.name = tag_seed.merchant_name
INNER JOIN dish d ON d.merchant_id = m.id AND d.name = tag_seed.dish_name
INNER JOIN tag t ON t.name = tag_seed.tag_name AND t.type = tag_seed.tag_type
ON DUPLICATE KEY UPDATE
  tag_id = VALUES(tag_id);

