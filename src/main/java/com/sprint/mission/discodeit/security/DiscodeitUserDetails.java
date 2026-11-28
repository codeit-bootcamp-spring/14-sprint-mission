package com.sprint.mission.discodeit.security;

import com.sprint.mission.discodeit.dto.data.UserDto;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

@Getter
@RequiredArgsConstructor
public class DiscodeitUserDetails implements UserDetails {
    private final UserDto userDto;
    private final String password;

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        //hasRole('ADMIN') 은 내부적으ㅗㄹ "ROLE_ADMIN" 권한을 찾으므로 접두사를 붙입니다.
        return List.of(new SimpleGrantedAuthority("ROLE_" + userDto.role().name()));
    }
    @Override
    public String getUsername() {
        return userDto.username();
    }
}

