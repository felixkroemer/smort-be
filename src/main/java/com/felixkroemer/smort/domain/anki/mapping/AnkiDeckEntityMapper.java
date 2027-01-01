package com.felixkroemer.smort.domain.anki.mapping;

import com.felixkroemer.smort.domain.anki.AnkiDeck;
import com.felixkroemer.smort.infrastructure.sqlite.anki.AnkiDeckEntity;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface AnkiDeckEntityMapper {

  AnkiDeck toAnkiDeck(AnkiDeckEntity entity);

  List<AnkiDeck> toAnkiDecks(List<AnkiDeckEntity> entities);
}
