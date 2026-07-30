package com.windchill.wcadmin.user;

import java.util.*;

import org.springframework.data.jpa.repository.*;

public interface UserRepository extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByUsername(String username);
    @Query("select count(u) from AppUser u join u.roles r where r.name='ROLE_ADMIN' and "
        + "u.enabled=true and u.accountLocked=false")
    long
    activeAdmins();
}
