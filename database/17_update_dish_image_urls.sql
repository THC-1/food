-- Fill image URLs for the 20 Chinese dish seed records.

SET NAMES utf8mb4;
USE eatnow;

UPDATE dish d
JOIN (
  SELECT '麻婆豆腐盖饭' name, '/api/v1/assets/preview/dish/20260526/麻婆豆腐盖饭.png' image_url
  UNION ALL SELECT '宫保鸡丁盖饭', '/api/v1/assets/preview/dish/20260526/宫保鸡丁盖饭.png'
  UNION ALL SELECT '番茄牛腩盖饭', '/api/v1/assets/preview/dish/20260526/番茄牛腩盖饭.png'
  UNION ALL SELECT '鱼香肉丝盖饭', '/api/v1/assets/preview/dish/20260526/鱼香肉丝盖饭.png'
  UNION ALL SELECT '小酥肉盖饭', '/api/v1/assets/preview/dish/20260526/小酥肉盖饭.png'
  UNION ALL SELECT '回锅肉盖饭', '/api/v1/assets/preview/dish/20260526/回锅肉盖饭.png'
  UNION ALL SELECT '红烧茄子盖饭', '/api/v1/assets/preview/dish/20260526/红烧茄子盖饭.png'
  UNION ALL SELECT '牛油果鸡胸能量碗', '/api/v1/assets/preview/dish/20260526/牛油果鸡胸能量碗.png'
  UNION ALL SELECT '照烧三文鱼轻食碗', '/api/v1/assets/preview/dish/20260526/照烧三文鱼轻食碗.png'
  UNION ALL SELECT '鲜虾藜麦轻食碗', '/api/v1/assets/preview/dish/20260526/鲜虾藜麦轻食碗.png'
  UNION ALL SELECT '豆腐蔬菜轻食碗', '/api/v1/assets/preview/dish/20260526/豆腐蔬菜轻食碗.png'
  UNION ALL SELECT '金枪鱼玉米沙拉碗', '/api/v1/assets/preview/dish/20260526/金枪鱼玉米沙拉碗.png'
  UNION ALL SELECT '鸡肉凯撒轻食碗', '/api/v1/assets/preview/dish/20260526/鸡肉凯撒轻食碗.png'
  UNION ALL SELECT '南瓜鸡肉糙米碗', '/api/v1/assets/preview/dish/20260526/南瓜鸡肉糙米碗.png'
  UNION ALL SELECT '蜜汁叉烧饭', '/api/v1/assets/preview/dish/20260526/蜜汁叉烧饭.png'
  UNION ALL SELECT '脆皮鸭腿饭', '/api/v1/assets/preview/dish/20260526/脆皮鸭腿饭.png'
  UNION ALL SELECT '蜜汁烤鸡饭', '/api/v1/assets/preview/dish/20260526/蜜汁烤鸡饭.png'
  UNION ALL SELECT '孜然羊肉串饭', '/api/v1/assets/preview/dish/20260526/孜然羊肉串饭.png'
  UNION ALL SELECT '烤肠鸡翅双拼饭', '/api/v1/assets/preview/dish/20260526/烤肠鸡翅双拼饭.png'
  UNION ALL SELECT '蒜香排骨饭', '/api/v1/assets/preview/dish/20260526/蒜香排骨饭.png'
) seed ON seed.name = d.name
SET d.cover_image_url = seed.image_url;

UPDATE dish_image di
JOIN dish d ON d.id = di.dish_id
JOIN (
  SELECT '麻婆豆腐盖饭' name, '/api/v1/assets/preview/dish/20260526/麻婆豆腐盖饭.png' image_url
  UNION ALL SELECT '宫保鸡丁盖饭', '/api/v1/assets/preview/dish/20260526/宫保鸡丁盖饭.png'
  UNION ALL SELECT '番茄牛腩盖饭', '/api/v1/assets/preview/dish/20260526/番茄牛腩盖饭.png'
  UNION ALL SELECT '鱼香肉丝盖饭', '/api/v1/assets/preview/dish/20260526/鱼香肉丝盖饭.png'
  UNION ALL SELECT '小酥肉盖饭', '/api/v1/assets/preview/dish/20260526/小酥肉盖饭.png'
  UNION ALL SELECT '回锅肉盖饭', '/api/v1/assets/preview/dish/20260526/回锅肉盖饭.png'
  UNION ALL SELECT '红烧茄子盖饭', '/api/v1/assets/preview/dish/20260526/红烧茄子盖饭.png'
  UNION ALL SELECT '牛油果鸡胸能量碗', '/api/v1/assets/preview/dish/20260526/牛油果鸡胸能量碗.png'
  UNION ALL SELECT '照烧三文鱼轻食碗', '/api/v1/assets/preview/dish/20260526/照烧三文鱼轻食碗.png'
  UNION ALL SELECT '鲜虾藜麦轻食碗', '/api/v1/assets/preview/dish/20260526/鲜虾藜麦轻食碗.png'
  UNION ALL SELECT '豆腐蔬菜轻食碗', '/api/v1/assets/preview/dish/20260526/豆腐蔬菜轻食碗.png'
  UNION ALL SELECT '金枪鱼玉米沙拉碗', '/api/v1/assets/preview/dish/20260526/金枪鱼玉米沙拉碗.png'
  UNION ALL SELECT '鸡肉凯撒轻食碗', '/api/v1/assets/preview/dish/20260526/鸡肉凯撒轻食碗.png'
  UNION ALL SELECT '南瓜鸡肉糙米碗', '/api/v1/assets/preview/dish/20260526/南瓜鸡肉糙米碗.png'
  UNION ALL SELECT '蜜汁叉烧饭', '/api/v1/assets/preview/dish/20260526/蜜汁叉烧饭.png'
  UNION ALL SELECT '脆皮鸭腿饭', '/api/v1/assets/preview/dish/20260526/脆皮鸭腿饭.png'
  UNION ALL SELECT '蜜汁烤鸡饭', '/api/v1/assets/preview/dish/20260526/蜜汁烤鸡饭.png'
  UNION ALL SELECT '孜然羊肉串饭', '/api/v1/assets/preview/dish/20260526/孜然羊肉串饭.png'
  UNION ALL SELECT '烤肠鸡翅双拼饭', '/api/v1/assets/preview/dish/20260526/烤肠鸡翅双拼饭.png'
  UNION ALL SELECT '蒜香排骨饭', '/api/v1/assets/preview/dish/20260526/蒜香排骨饭.png'
) seed ON seed.name = d.name
SET di.image_url = seed.image_url
WHERE di.is_cover = 1;

UPDATE dish_image di
JOIN dish d ON d.id = di.dish_id
JOIN (
  SELECT '麻婆豆腐盖饭' name, '/api/v1/assets/preview/dish/20260526/麻婆豆腐盖饭.png' image_url
  UNION ALL SELECT '宫保鸡丁盖饭', '/api/v1/assets/preview/dish/20260526/宫保鸡丁盖饭.png'
  UNION ALL SELECT '番茄牛腩盖饭', '/api/v1/assets/preview/dish/20260526/番茄牛腩盖饭.png'
  UNION ALL SELECT '鱼香肉丝盖饭', '/api/v1/assets/preview/dish/20260526/鱼香肉丝盖饭.png'
  UNION ALL SELECT '小酥肉盖饭', '/api/v1/assets/preview/dish/20260526/小酥肉盖饭.png'
  UNION ALL SELECT '回锅肉盖饭', '/api/v1/assets/preview/dish/20260526/回锅肉盖饭.png'
  UNION ALL SELECT '红烧茄子盖饭', '/api/v1/assets/preview/dish/20260526/红烧茄子盖饭.png'
  UNION ALL SELECT '牛油果鸡胸能量碗', '/api/v1/assets/preview/dish/20260526/牛油果鸡胸能量碗.png'
  UNION ALL SELECT '照烧三文鱼轻食碗', '/api/v1/assets/preview/dish/20260526/照烧三文鱼轻食碗.png'
  UNION ALL SELECT '鲜虾藜麦轻食碗', '/api/v1/assets/preview/dish/20260526/鲜虾藜麦轻食碗.png'
  UNION ALL SELECT '豆腐蔬菜轻食碗', '/api/v1/assets/preview/dish/20260526/豆腐蔬菜轻食碗.png'
  UNION ALL SELECT '金枪鱼玉米沙拉碗', '/api/v1/assets/preview/dish/20260526/金枪鱼玉米沙拉碗.png'
  UNION ALL SELECT '鸡肉凯撒轻食碗', '/api/v1/assets/preview/dish/20260526/鸡肉凯撒轻食碗.png'
  UNION ALL SELECT '南瓜鸡肉糙米碗', '/api/v1/assets/preview/dish/20260526/南瓜鸡肉糙米碗.png'
  UNION ALL SELECT '蜜汁叉烧饭', '/api/v1/assets/preview/dish/20260526/蜜汁叉烧饭.png'
  UNION ALL SELECT '脆皮鸭腿饭', '/api/v1/assets/preview/dish/20260526/脆皮鸭腿饭.png'
  UNION ALL SELECT '蜜汁烤鸡饭', '/api/v1/assets/preview/dish/20260526/蜜汁烤鸡饭.png'
  UNION ALL SELECT '孜然羊肉串饭', '/api/v1/assets/preview/dish/20260526/孜然羊肉串饭.png'
  UNION ALL SELECT '烤肠鸡翅双拼饭', '/api/v1/assets/preview/dish/20260526/烤肠鸡翅双拼饭.png'
  UNION ALL SELECT '蒜香排骨饭', '/api/v1/assets/preview/dish/20260526/蒜香排骨饭.png'
) seed ON seed.name = d.name
SET di.image_url = seed.image_url
WHERE di.is_cover = 0;

