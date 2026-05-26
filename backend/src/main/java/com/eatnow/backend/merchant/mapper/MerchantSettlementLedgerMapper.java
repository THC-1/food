package com.eatnow.backend.merchant.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eatnow.backend.merchant.entity.MerchantSettlementLedger;
import com.eatnow.backend.merchant.vo.SettlementLedgerVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface MerchantSettlementLedgerMapper extends BaseMapper<MerchantSettlementLedger> {

    List<SettlementLedgerVo> selectLedgerPage(@Param("merchantId") Long merchantId,
                                               @Param("offset") long offset,
                                               @Param("size") int size);
}
