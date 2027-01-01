package com.felixkroemer.smort.domain.deck.mapping;

import com.felixkroemer.smort.domain.deck.Jotting;
import com.felixkroemer.smort.infrastructure.dynamodb.deck.JottingEntity;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface JottingEntityMapper {

  Jotting toJotting(JottingEntity entity);
}
