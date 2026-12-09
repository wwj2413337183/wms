package com.fast.wms.service;

import com.fast.wms.domain.DashboardStats;
import com.fast.wms.domain.DashboardTrend;

import java.util.List;

/**
 * 首页看板统计 服务接口
 */
public interface IDashboardService {

    /**
     * 汇总看板统计数据
     */
    DashboardStats selectDashboardStats();

    /**
     * 出入库趋势
     */
    List<DashboardTrend> selectTrendList(Integer days);
}