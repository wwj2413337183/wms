package com.fast.wms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fast.wms.domain.StockInItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 入库单明细 Mapper
 */
@Mapper
public interface StockInItemMapper extends BaseMapper<StockInItem> {

    /**
     * 查询某张入库单的全部明细(联表带出商品编码/名称/规格/单位与库位编码)
     * @param stockInId 入库单ID
     * @return 明细列表
     */
    List<StockInItem> selectItemsByStockInId(@Param("stockInId") Long stockInId);

    /**
     * 删除某张入库单的全部明细(修改入库单时先删后插)
     * @param stockInId 入库单ID
     * @return 删除的行数
     */
    int deleteByStockInId(@Param("stockInId") Long stockInId);
}