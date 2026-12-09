package com.fast.wms.controller;

import com.fast.system.controller.BaseController;
import com.fast.system.domain.AjaxResult;
import com.fast.wms.service.IDashboardService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 首页看板
 */
@RestController
@RequestMapping("/wms/dashboard")
public class DashboardController extends BaseController {
    @Resource
    private IDashboardService dashboardService;

    /**
     * 看板统计数据(库存概况/出入库概况/待办数据, 一次性返回全部)
     */
    @GetMapping("/selectDashboardStats")
    public AjaxResult selectDashboardStats() {
        return success(dashboardService.selectDashboardStats());
    }

    /**
     * 出入库趋势
     */
    @GetMapping("/selectTrendList")
    public AjaxResult selectTrendList(Integer days) {
        return success(dashboardService.selectTrendList(days));
    }

}