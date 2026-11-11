package com.jiyu.community.service;

import com.jiyu.community.dto.CommunityDtos;
import com.jiyu.user.entity.UserDO;
import com.jiyu.user.service.UserAccountService;
import java.util.Map;
import java.util.HashMap;
import java.util.Set;
import java.util.HashSet;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** 统一作者查询与未知用户回退；批量查询去重且空集合不发 SQL。 */
@Component
@RequiredArgsConstructor
public class ContentAuthorResolver {
    private final UserAccountService userAccountService;

    /** 列表批量读取作者，空页不发查询，缺失用户保持原回退。 */
    public Map<Long, CommunityDtos.AuthorView> authors(java.util.List<Long> userIds) {
        Map<Long, CommunityDtos.AuthorView> result = new HashMap<>();
        if (userIds.isEmpty())
            return result;
        Set<Long> uniqueIds = new HashSet<>(userIds);
        for (Long id : uniqueIds)
            result.put(id, new CommunityDtos.AuthorView(id, "unknown", "未知用户"));
        for (UserDO user : userAccountService.findByIds(uniqueIds))
            result.put(user.getId(), new CommunityDtos.AuthorView(user.getId(), user.getUsername(), user.getNickname()));
        return result;
    }

    public CommunityDtos.AuthorView author(Long userId) {
        UserDO user = userAccountService.findById(userId);
        if (user == null)
            return new CommunityDtos.AuthorView(userId, "unknown", "未知用户");
        return new CommunityDtos.AuthorView(user.getId(), user.getUsername(), user.getNickname());
    }
}
