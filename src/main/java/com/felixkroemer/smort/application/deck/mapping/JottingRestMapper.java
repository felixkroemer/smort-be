package com.felixkroemer.smort.application.deck.mapping;

import com.felixkroemer.smort.application.deck.dto.JottingResponse;
import com.felixkroemer.smort.domain.deck.Jotting;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface JottingRestMapper {

  JottingResponse toJottingResponse(Jotting jotting);

  List<JottingResponse> toJottingResponse(List<Jotting> jottings);
}
