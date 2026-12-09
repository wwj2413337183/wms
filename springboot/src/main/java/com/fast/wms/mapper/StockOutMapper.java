package com.fast.wms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.wms.domain.StockOut;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 出库单 Mapper
 */
@Mapper
public interface StockOutMapper extends BaseMapper<StockOut> {

    /**
     * 分页查询出库单列表(联表带出仓库名称与客户名称)
     * @param page 分页对象
     * @param stockOut 查询参数(单号/类型/状态/仓库/时间段)
     * @return 分页结果
     */
    Page<StockOut> selectStockOutList(@Param("page") Page<StockOut> page, @Param("stockOut") StockOut stockOut);

    /**
     * 根据出库单ID查询出库单主单(联表带出名称, 详情接口用)
     * @param stockOutId 出库单ID
     * @return 出库单主单
     */
    StockOut selectStockOutByStockOutId(@Param("stockOutId") Long stockOutId);

    /**
     * 查询单号前缀下的最大单号(单号生成用: CK+日期+4位流水, 取当天最大流水+1)
     * @param prefix 单号前缀(如 CK20261030)
     * @return 当前最大单号, 没有则返回 null
     */
    String selectStockOutMaxNo(@Param("prefix") String prefix);
}