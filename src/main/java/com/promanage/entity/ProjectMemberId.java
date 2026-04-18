package com.promanage.entity;

import lombok.*;
import java.io.Serializable;
import java.util.UUID;

@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class ProjectMemberId implements Serializable {
    private UUID project;
    private UUID user;
}
