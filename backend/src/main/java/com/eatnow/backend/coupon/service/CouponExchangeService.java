package com.eatnow.backend.coupon.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.eatnow.backend.common.exception.BusinessException;
import com.eatnow.backend.common.utils.SecurityUtils;
import com.eatnow.backend.coupon.entity.CouponExchangeItem;
import com.eatnow.backend.coupon.entity.CouponTemplate;
import com.eatnow.backend.coupon.entity.PointAccount;
import com.eatnow.backend.coupon.entity.UserCoupon;
import com.eatnow.backend.coupon.mapper.CouponExchangeItemMapper;
import com.eatnow.backend.coupon.mapper.CouponTemplateMapper;
import com.eatnow.backend.coupon.mapper.UserCouponMapper;
import com.eatnow.backend.coupon.vo.CouponExchangeCatalogVo;
import com.eatnow.backend.coupon.vo.CouponExchangeItemVo;
import com.eatnow.backend.coupon.vo.CouponExchangePreviewVo;
import com.eatnow.backend.coupon.vo.CouponExchangeResultVo;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CouponExchangeService {

    private static final String STATUS_ACTIVE = "ACTIVE";

    private final CouponExchangeItemMapper exchangeItemMapper;
    private final CouponTemplateMapper templateMapper;
    private final UserCouponMapper userCouponMapper;
    private final CouponPointService pointService;
    private final CouponTemplateIssuer issuer;
    private final UserCouponVoFactory userCouponVoFactory;

    public CouponExchangeCatalogVo catalog() {
        Long userId = SecurityUtils.getCurrentUserId();
        CouponExchangeCatalogVo catalog = new CouponExchangeCatalogVo();
        catalog.setPointBalance(pointService.balanceOf(userId));
        catalog.setItems(activeItems().stream().map(this::toItemVo).toList());
        return catalog;
    }

    public List<CouponExchangePreviewVo> preview(int limit) {
        return activeItems().stream()
                .limit(limit)
                .map(this::toPreviewVo)
                .toList();
    }

    @Transactional
    public CouponExchangeResultVo redeem(Long exchangeItemId) {
        Long userId = SecurityUtils.getCurrentUserId();
        CouponExchangeItem item = getActiveExchangeItem(exchangeItemId);
        CouponTemplate template = getActiveTemplate(item.getCouponTemplateId());
        deductInventory(item);
        PointAccount account = pointService.deduct(
                userId,
                item.getPointCost(),
                "COUPON_EXCHANGE",
                item.getId(),
                "Coupon point exchange"
        );
        UserCoupon coupon = issuer.issue(userId, template, "POINT_EXCHANGE", LocalDateTime.now());
        userCouponMapper.insert(coupon);
        CouponExchangeResultVo result = new CouponExchangeResultVo();
        result.setCoupon(userCouponVoFactory.from(coupon));
        result.setPointBalance(account.getBalance());
        return result;
    }

    private List<CouponExchangeItem> activeItems() {
        return exchangeItemMapper.selectList(
                new LambdaQueryWrapper<CouponExchangeItem>()
                        .eq(CouponExchangeItem::getStatus, STATUS_ACTIVE)
                        .orderByAsc(CouponExchangeItem::getSortOrder)
        );
    }

    private CouponExchangeItem getActiveExchangeItem(Long exchangeItemId) {
        CouponExchangeItem item = exchangeItemMapper.selectOne(
                new LambdaQueryWrapper<CouponExchangeItem>()
                        .eq(CouponExchangeItem::getId, exchangeItemId)
                        .eq(CouponExchangeItem::getStatus, STATUS_ACTIVE)
                        .last("LIMIT 1")
        );
        if (item == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "coupon exchange item not found");
        }
        return item;
    }

    private CouponTemplate getActiveTemplate(Long templateId) {
        CouponTemplate template = templateMapper.selectOne(
                new LambdaQueryWrapper<CouponTemplate>()
                        .eq(CouponTemplate::getId, templateId)
                        .eq(CouponTemplate::getStatus, STATUS_ACTIVE)
                        .last("LIMIT 1")
        );
        if (template == null) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "coupon template is unavailable");
        }
        return template;
    }

    private void deductInventory(CouponExchangeItem item) {
        if (item.getRemainingStock() == null) {
            return;
        }
        if (item.getRemainingStock() <= 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "coupon exchange item is sold out");
        }
        int affected = exchangeItemMapper.update(
                null,
                new LambdaUpdateWrapper<CouponExchangeItem>()
                        .eq(CouponExchangeItem::getId, item.getId())
                        .gt(CouponExchangeItem::getRemainingStock, 0)
                        .setSql("remaining_stock = remaining_stock - 1")
        );
        if (affected == 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "coupon exchange item is sold out");
        }
    }

    private CouponExchangeItemVo toItemVo(CouponExchangeItem item) {
        CouponExchangePreviewVo preview = toPreviewVo(item);
        CouponExchangeItemVo vo = new CouponExchangeItemVo();
        vo.setId(preview.getId());
        vo.setCouponName(preview.getCouponName());
        vo.setThresholdAmount(preview.getThresholdAmount());
        vo.setDiscountAmount(preview.getDiscountAmount());
        vo.setDiscountRate(preview.getDiscountRate());
        vo.setDiscountType(preview.getDiscountType());
        vo.setValidDays(preview.getValidDays());
        vo.setPointCost(preview.getPointCost());
        vo.setRemainingStock(item.getRemainingStock());
        return vo;
    }

    private CouponExchangePreviewVo toPreviewVo(CouponExchangeItem item) {
        CouponTemplate template = getActiveTemplate(item.getCouponTemplateId());
        CouponExchangePreviewVo vo = new CouponExchangePreviewVo();
        vo.setId(item.getId());
        vo.setCouponName(template.getTemplateName());
        vo.setDiscountType(template.getDiscountType());
        vo.setThresholdAmount(template.getThresholdAmount());
        vo.setDiscountAmount(template.getDiscountAmount());
        vo.setDiscountRate(template.getDiscountRate());
        vo.setValidDays(template.getValidDays());
        vo.setPointCost(item.getPointCost());
        return vo;
    }
}
