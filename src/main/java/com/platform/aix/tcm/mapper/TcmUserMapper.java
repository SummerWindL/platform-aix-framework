package com.platform.aix.tcm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.platform.aix.tcm.model.TcmUser;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@DS("zysj")
@Repository
public interface TcmUserMapper {
    TcmUser selectByEmail(@Param("email") String email);

    TcmUser selectById(@Param("userId") String userId);

    List<TcmUser> selectAll();

    long countAll();

    int insert(TcmUser user);

    int updateRole(@Param("userId") String userId, @Param("role") String role);

    int incrementTokenVersion(@Param("userId") String userId);

    int updatePasswordHash(@Param("userId") String userId, @Param("passwordHash") String passwordHash);

    int updateEnabled(@Param("userId") String userId, @Param("enabled") boolean enabled);

    int deleteById(@Param("userId") String userId);
}
