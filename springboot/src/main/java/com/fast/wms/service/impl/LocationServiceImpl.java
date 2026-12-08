package com.fast.wms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.wms.domain.Area;
import com.fast.wms.domain.Location;
import com.fast.wms.mapper.AreaMapper;
import com.fast.wms.mapper.LocationMapper;
import com.fast.wms.service.ILocationService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

/**
 * 库位 业务处理类
 */
@Service
public class LocationServiceImpl implements ILocationService {
    @Resource
    private LocationMapper locationMapper;
    //校验所属库区是否存在时使用
    @Resource
    private AreaMapper areaMapper;

    /**
     * 查询库位列表(不分页, 树形组装时用)
     * @param location 查询参数
     * @return 库位列表数据
     */
    @Override
    public List<Location> selectLocationList(Location location) {
        return locationMapper.selectLocationList(location);
    }

    /**
     * 分页查询库位列表
     * @param page 分页对象
     * @param location 查询参数
     * @return 分页结果
     */
    @Override
    public Page<Location> selectLocationList(Page<Location> page, Location location) {
        return locationMapper.selectLocationList(page, location);
    }

    /**
     * 根据库位ID查询库位信息
     * @param locationId 库位ID
     * @return 库位信息
     */
    @Override
    public Location selectLocationByLocationId(Long locationId) {
        return locationMapper.selectById(locationId);
    }

    /**
     * 新增库位
     * @param location 表单参数
     * @return 是否新增成功
     */
    @Override
    public int insertLocation(Location location) {
        //校验1: 所属库区必须存在(防止传入一个不存在的 area_id 变成孤儿数据)
        Area area = areaMapper.selectById(location.getAreaId());
        if (area == null) {
            throw new RuntimeException("所属库区不存在或已被删除");
        }

        /*
         * 校验2: 库位编码在"同一库区内"唯一
         * 规则: 唯一性限定在同级范围内, 不同库区下允许出现同编码库位
         * 对应 SQL: where area_id = ? and location_code = ?
         */
        Location exist = locationMapper.selectOne(new QueryWrapper<Location>()
                .eq("area_id", location.getAreaId())
                .eq("location_code", location.getLocationCode()));
        if (exist != null) {
            throw new RuntimeException("库位编码'" + location.getLocationCode() + "'在库区【" + area.getAreaName() + "】下已存在");
        }

        //执行插入(创建时间由数据库 DEFAULT CURRENT_TIMESTAMP 自动填充)
        return locationMapper.insert(location);
    }

    /**
     * 修改库位
     * @param location 表单参数
     * @return 是否修改成功
     */
    @Override
    public int updateLocation(Location location) {
        //校验1: 所属库区必须存在(支持把库位调整到别的库区下)
        Area area = areaMapper.selectById(location.getAreaId());
        if (area == null) {
            throw new RuntimeException("所属库区不存在或已被删除");
        }

        /*
         * 校验2: 库位编码在"同一库区内"唯一(排除自己)
         * 对应 SQL: where area_id = ? and location_code = ? and location_id != ?
         */
        Location exist = locationMapper.selectOne(new QueryWrapper<Location>()
                .eq("area_id", location.getAreaId())
                .eq("location_code", location.getLocationCode())
                .ne("location_id", location.getLocationId()));
        if (exist != null) {
            throw new RuntimeException("库位编码'" + location.getLocationCode() + "'在库区【" + area.getAreaName() + "】下已存在");
        }

        return locationMapper.updateById(location);
    }

    /**
     * 删除库位(库位是最底层节点, 暂无下级引用, 直接删除; 后续库存模块上线后再补"有库存禁删"校验)
     * @param locationIds 库位ID数组
     * @return 是否删除成功
     */
    @Override
    public int deleteLocationByLocationIds(Long[] locationIds) {
        return locationMapper.deleteBatchIds(Arrays.asList(locationIds));
    }
}