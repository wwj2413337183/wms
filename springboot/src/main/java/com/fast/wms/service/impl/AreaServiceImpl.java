package com.fast.wms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.wms.domain.Area;
import com.fast.wms.domain.Location;
import com.fast.wms.domain.Warehouse;
import com.fast.wms.mapper.AreaMapper;
import com.fast.wms.mapper.LocationMapper;
import com.fast.wms.mapper.WarehouseMapper;
import com.fast.wms.service.IAreaService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

/**
 * 库区 业务处理类
 */
@Service
public class AreaServiceImpl implements IAreaService {
    @Resource
    private AreaMapper areaMapper;
    //校验所属仓库是否存在、删除前校验库位引用时使用
    @Resource
    private WarehouseMapper warehouseMapper;
    @Resource
    private LocationMapper locationMapper;

    /**
     * 查询库区列表(不分页, 树形组装时用)
     * @param area 查询参数
     * @return 库区列表数据
     */
    @Override
    public List<Area> selectAreaList(Area area) {
        return areaMapper.selectAreaList(area);
    }

    /**
     * 分页查询库区列表
     * @param page 分页对象
     * @param area 查询参数
     * @return 分页结果
     */
    @Override
    public Page<Area> selectAreaList(Page<Area> page, Area area) {
        return areaMapper.selectAreaList(page, area);
    }

    /**
     * 根据仓库ID查询其下属库区列表(下拉选择框数据源, 不分页)
     * @param warehouseId 仓库ID
     * @return 该仓库下的全部库区
     */
    @Override
    public List<Area> selectAreaByWarehouseId(Long warehouseId) {
        //构造只常仓库ID条件的查询对象, 复用不带分页的列表查询
        Area query = new Area();
        query.setWarehouseId(warehouseId);
        return areaMapper.selectAreaList(query);
    }

    /**
     * 根据库区ID查询库区信息
     * @param areaId 库区ID
     * @return 库区信息
     */
    @Override
    public Area selectAreaByAreaId(Long areaId) {
        return areaMapper.selectById(areaId);
    }

    /**
     * 新增库区
     * @param area 表单参数
     * @return 是否新增成功
     */
    @Override
    public int insertArea(Area area) {
        //校验1: 所属仓库必须存在(防止传入一个不存在的 warehouse_id 变成孤儿数据)
        Warehouse warehouse = warehouseMapper.selectById(area.getWarehouseId());
        if (warehouse == null) {
            throw new RuntimeException("所属仓库不存在或已被删除");
        }

        /*
         * 校验2: 库区编码在"同一仓库内"唯一
         * 规则: 唯一性限定在同级范围内, 不同仓库下允许出现同编码库区
         * 对应 SQL: where warehouse_id = ? and area_code = ?
         */
        Area exist = areaMapper.selectOne(new QueryWrapper<Area>()
                .eq("warehouse_id", area.getWarehouseId())
                .eq("area_code", area.getAreaCode()));
        if (exist != null) {
            throw new RuntimeException("库区编码'" + area.getAreaCode() + "'在仓库【" + warehouse.getWarehouseName() + "】下已存在");
        }

        //执行插入(创建时间由数据库 DEFAULT CURRENT_TIMESTAMP 自动填充)
        return areaMapper.insert(area);
    }

    /**
     * 修改库区
     * @param area 表单参数
     * @return 是否修改成功
     */
    @Override
    public int updateArea(Area area) {
        //校验1: 所属仓库必须存在(支持把库区调整到别的仓库下)
        Warehouse warehouse = warehouseMapper.selectById(area.getWarehouseId());
        if (warehouse == null) {
            throw new RuntimeException("所属仓库不存在或已被删除");
        }

        /*
         * 校验2: 库区编码在"同一仓库内"唯一(排除自己)
         * 对应 SQL: where warehouse_id = ? and area_code = ? and area_id != ?
         */
        Area exist = areaMapper.selectOne(new QueryWrapper<Area>()
                .eq("warehouse_id", area.getWarehouseId())
                .eq("area_code", area.getAreaCode())
                .ne("area_id", area.getAreaId()));
        if (exist != null) {
            throw new RuntimeException("库区编码'" + area.getAreaCode() + "'在仓库【" + warehouse.getWarehouseName() + "】下已存在");
        }

        return areaMapper.updateById(area);
    }

    /**
     * 删除库区(删除前校验库区下无库位)
     * @param areaIds 库区ID数组
     * @return 是否删除成功
     */
    @Override
    public int deleteAreaByAreaIds(Long[] areaIds) {
        /*
         * 逐个校验: 只要有一个库区下还挂着库位, 就整批拒绝删除
         * 防止删掉库区后库位变成"孤儿数据"(area_id 指向不存在的库区)
         */
        for (Long areaId : areaIds) {
            Long count = locationMapper.selectCount(new QueryWrapper<Location>()
                    .eq("area_id", areaId));
            if (count > 0) {
                Area area = areaMapper.selectById(areaId);
                String name = area != null ? area.getAreaName() : String.valueOf(areaId);
                throw new RuntimeException("库区【" + name + "】下存在库位, 请先删除库位后再删除库区");
            }
        }
        return areaMapper.deleteBatchIds(Arrays.asList(areaIds));
    }
}