package com.fast.wms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.wms.domain.StockIn;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 入库单 Mapper
 */
@Mapper
public interface StockInMapper extends BaseMapper<StockIn> {

    /**
     * 分页查询入库单列表(联表带出仓库名称与供应商/客户名称)
     * @param page 分页对象
     * @param stockIn 查询参数(单号/类型/状态/仓库/时间段)
     * @return 分页结果
     */
    Page<StockIn> selectStockInList(@Param("page") Page<StockIn> page, @Param("stockIn") StockIn stockIn);

    /**
     * 根据入库单ID查询入库单主单(联表带出名称, 详情接口用)
     * @param stockInId 入库单ID
     * @return 入库单主单
     */
    StockIn selectStockInByStockInId(@Param("stockInId") Long stockInId);

    /**
     * 查询单号前缀下的最大单号(单号生成用: RK+日期+4位流水, 取当天最大流水+1)
     * @param prefix 单号前缀(如 RK20261030)
     * @return 当前最大单号, 没有则返回 null
     */
    String selectStockInMaxNo(@Param("prefix") String prefix);
}