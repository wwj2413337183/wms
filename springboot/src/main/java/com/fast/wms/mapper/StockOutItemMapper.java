package com.fast.wms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fast.wms.domain.StockOutItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 出库单明细 Mapper
 */
@Mapper
public interface StockOutItemMapper extends BaseMapper<StockOutItem> {

    /**
     * 查询某张出库单的全部明细(联表带出商品编码/名称/规格/单位与库位编码)
     * @param stockOutId 出库单ID
     * @return 明细列表
     */
    List<StockOutItem> selectItemsByStockOutId(@Param("stockOutId") Long stockOutId);

    /**
     * 删除某张出库单的全部明细(修改出库单时先删后插)
     * @param stockOutId 出库单ID
     * @return 删除的行数
     */
    int deleteByStockOutId(@Param("stockOutId") Long stockOutId);
}