package com.fast.wms.mapper;

import com.fast.wms.domain.DashboardStats;
import com.fast.wms.domain.DashboardTrend;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 首页看板统计 Mapper
 */
@Mapper
public interface DashboardMapper {
    /**
     * 库存概况: 在库总数量 / 有库存SKU数 / 有存货库位数(仅统计 qty>0)
     */
    DashboardStats selectInventoryStats();

    /**
     * 入库概况: 今日/本月已入库单量与数量 + 待审核单量(按 create_time 口径近似)
     */
    DashboardStats selectStockInStats();

    /**
     * 出库概况: 今日/本月已出库单量与数量 + 待审核单量(口径同入库)
     */
    DashboardStats selectStockOutStats();

    /**
     * 其他待办: 待审核调整单数 + 进行中盘点单数
     */
    DashboardStats selectTodoStats();

    /**
     * 出入库趋势
     */
    List<DashboardTrend> selectTrendList(@Param("startDate") String startDate);

}