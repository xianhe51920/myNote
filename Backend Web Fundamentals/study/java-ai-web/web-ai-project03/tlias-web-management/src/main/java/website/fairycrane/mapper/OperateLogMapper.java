package website.fairycrane.mapper;

import com.github.pagehelper.Page;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import website.fairycrane.pojo.OprateLog;

@Mapper
public interface OperateLogMapper {

    //插入日志数据
    @Insert("""
            insert into operate_log (operate_emp_id, operate_time, class_name, method_name, method_params, return_value, cost_time)
            values (#{operateEmpId}, #{operateTime}, #{className}, #{methodName}, #{methodParams}, #{returnValue}, #{costTime})
            """)
    public void insert(OprateLog log);

    // 分页查询操作日志
    @Select("""
            select id, operate_emp_id, operate_time, class_name, method_name, method_params, return_value, cost_time
            from operate_log
            """)
    Page<OprateLog> page();

}
