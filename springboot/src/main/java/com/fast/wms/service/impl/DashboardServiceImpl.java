package com.fast.wms.service.impl;

import com.fast.wms.domain.DashboardStats;
import com.fast.wms.domain.DashboardTrend;
import com.fast.wms.mapper.DashboardMapper;
import com.fast.wms.service.IDashboardService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

/**
 * 首页看板统计 业务处理
 */
@Service
public class DashboardServiceImpl implements IDashboardService {
    @Resource
    private DashboardMapper dashboardMapper;

    /**
     * 汇总看板统计数据
     */
    @Override
    public DashboardStats selectDashboardStats() {
        DashboardStats stats = dashboardMapper.selectInventoryStats();
        DashboardStats inStats = dashboardMapper.selectStockInStats();
        DashboardStats outStats = dashboardMapper.selectStockOutStats();
        DashboardStats todoStats = dashboardMapper.selectTodoStats();
        stats.setTodayInCount(inStats.getTodayInCount());
        stats.setTodayInQty(inStats.getTodayInQty());
        stats.setMonthInCount(inStats.getMonthInCount());
        stats.setMonthInQty(inStats.getMonthInQty());
        stats.setPendingInCount(inStats.getPendingInCount());
        stats.setTodayOutCount(outStats.getTodayOutCount());
        stats.setTodayOutQty(outStats.getTodayOutQty());
        stats.setMonthOutCount(outStats.getMonthOutCount());
        stats.setMonthOutQty(outStats.getMonthOutQty());
        stats.setPendingOutCount(outStats.getPendingOutCount());
        stats.setPendingAdjustCount(todoStats.getPendingAdjustCount());
        stats.setCheckingCount(todoStats.getCheckingCount());
        return stats;
    }

    /**
     * 出入库趋势
     */
    @Override
    public List<DashboardTrend> selectTrendList(Integer days) {
        //近N天并且包含今天: 今天 - (days-1) = 起始日
        String startDate = LocalDate.now().minusDays(days - 1).toString();
        return dashboardMapper.selectTrendList(startDate);
    }
}