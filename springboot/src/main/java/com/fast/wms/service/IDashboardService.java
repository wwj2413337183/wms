package com.fast.wms.service;

import com.fast.wms.domain.DashboardStats;

/**
 * 首页看板统计 服务接口
 */
public interface IDashboardService {

    /**
     * 汇总看板统计数据
     */
    DashboardStats selectDashboardStats();
}