package com.fast.wms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.wms.domain.StockMove;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 移库单 Mapper
 */
@Mapper
public interface StockMoveMapper extends BaseMapper<StockMove> {

    /**
     * 分页查询移库单列表(联表带出仓库名称、商品编码名称与源/目标库位编码)
     * @param page 分页对象
     * @param stockMove 查询参数(单号/状态/仓库/商品关键词/时间段)
     * @return 分页结果
     */
    Page<StockMove> selectStockMoveList(@Param("page") Page<StockMove> page, @Param("stockMove") StockMove stockMove);

    /**
     * 根据移库单ID查询移库单(联表带出名称编码, 详情与执行报错文案用)
     * @param moveId 移库单ID
     * @return 移库单
     */
    StockMove selectStockMoveByMoveId(@Param("moveId") Long moveId);

    /**
     * 查询单号前缀下的最大单号(单号生成用: YK+日期+4位流水, 取当天最大流水+1)
     * @param prefix 单号前缀(如 YK20261030)
     * @return 当前最大单号, 没有则返回 null
     */
    String selectStockMoveMaxNo(@Param("prefix") String prefix);
}