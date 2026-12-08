package com.fast.wms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.system.controller.BaseController;
import com.fast.system.domain.AjaxResult;
import com.fast.system.domain.TableDataInfo;
import com.fast.wms.domain.Location;
import com.fast.wms.service.ILocationService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

/**
 * 库位信息
 */
@RestController
@RequestMapping("/wms/location")
public class LocationController extends BaseController {
    @Resource
    private ILocationService locationService;

    /**
     * 分页查询库位列表(按所属库区过滤)
     */
    @GetMapping("/selectLocationList")
    public TableDataInfo selectLocationList(Location location) {
        Page<Location> page = startPage();
        page = locationService.selectLocationList(page, location);
        return getDataTable(page);
    }

    /**
     * 根据库位ID查询库位信息
     */
    @GetMapping("/selectLocationByLocationId/{locationId}")
    public AjaxResult selectLocationByLocationId(@PathVariable Long locationId) {
        return success(locationService.selectLocationByLocationId(locationId));
    }

    /**
     * 新增库位
     */
    @PostMapping("/insertLocation")
    public AjaxResult insertLocation(@RequestBody Location location) {
        return toAjax(locationService.insertLocation(location));
    }

    /**
     * 修改库位
     */
    @PutMapping("/updateLocation")
    public AjaxResult updateLocation(@RequestBody Location location) {
        return toAjax(locationService.updateLocation(location));
    }

    /**
     * 删除库位
     */
    @DeleteMapping("/deleteLocationByLocationIds/{locationIds}")
    public AjaxResult deleteLocationByLocationIds(@PathVariable Long[] locationIds) {
        return toAjax(locationService.deleteLocationByLocationIds(locationIds));
    }
}