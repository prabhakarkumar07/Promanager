package com.promanage.util;

import com.promanage.dto.response.IssueResponse;
import com.promanage.entity.Issue;

public interface IssueMapper {
    IssueResponse toResponse(Issue issue);
}
