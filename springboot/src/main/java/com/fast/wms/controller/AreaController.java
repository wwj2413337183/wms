package com.fast.wms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.system.controller.BaseController;
import com.fast.system.domain.AjaxResult;
import com.fast.system.domain.TableDataInfo;
import com.fast.wms.domain.Area;
import com.fast.wms.service.IAreaService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 库区信息
 */
@RestController
@RequestMapping("/wms/area")
public class AreaController extends BaseController {
    @Resource
    private IAreaService areaService;

    /**
     * 分页查询库区列表(按所属仓库过滤)
     */
    @GetMapping("/selectAreaList")
    public TableDataInfo selectAreaList(Area area) {
        Page<Area> page = startPage();
        page = areaService.selectAreaList(page, area);
        return getDataTable(page);
    }

    /**
     * 根据仓库ID查询其下属库区列表(不分页, 库位表单的"所属库区"级联下拉数据源)
     */
    @GetMapping("/selectAreaByWarehouseId/{warehouseId}")
    public AjaxResult selectAreaByWarehouseId(@PathVariable Long warehouseId) {
        List<Area> list = areaService.selectAreaByWarehouseId(warehouseId);
        return success(list);
    }

    /**
     * 根据库区ID查询库区信息
     */
    @GetMapping("/selectAreaByAreaId/{areaId}")
    public AjaxResult selectAreaByAreaId(@PathVariable Long areaId) {
        return success(areaService.selectAreaByAreaId(areaId));
    }

    /**
     * 新增库区
     */
    @PostMapping("/insertArea")
    public AjaxResult insertArea(@RequestBody Area area) {
        return toAjax(areaService.insertArea(area));
    }

    /**
     * 修改库区
     */
    @PutMapping("/updateArea")
    public AjaxResult updateArea(@RequestBody Area area) {
        return toAjax(areaService.updateArea(area));
    }

    /**
     * 删除库区(有库位挂靠时后端校验拦截)
     */
    @DeleteMapping("/deleteAreaByAreaIds/{areaIds}")
    public AjaxResult deleteAreaByAreaIds(@PathVariable Long[] areaIds) {
        return toAjax(areaService.deleteAreaByAreaIds(areaIds));
    }
}