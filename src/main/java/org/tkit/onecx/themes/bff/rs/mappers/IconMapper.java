package org.tkit.onecx.themes.bff.rs.mappers;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.tkit.quarkus.rs.mappers.OffsetDateTimeMapper;

import gen.org.tkit.onecx.theme.bff.clients.model.DeleteIconSetResponse;
import gen.org.tkit.onecx.theme.bff.clients.model.GetIconSetsResponse;
import gen.org.tkit.onecx.theme.bff.clients.model.IconCriteria;
import gen.org.tkit.onecx.theme.bff.clients.model.IconListResponse;
import gen.org.tkit.onecx.theme.bff.clients.model.IconSet;
import gen.org.tkit.onecx.theme.bff.clients.model.UpdateIcon;
import gen.org.tkit.onecx.theme.bff.rs.internal.model.DeleteIconSetResponseDTO;
import gen.org.tkit.onecx.theme.bff.rs.internal.model.GetIconSetsResponseDTO;
import gen.org.tkit.onecx.theme.bff.rs.internal.model.IconCriteriaDTO;
import gen.org.tkit.onecx.theme.bff.rs.internal.model.IconListResponseDTO;
import gen.org.tkit.onecx.theme.bff.rs.internal.model.IconSetDTO;
import gen.org.tkit.onecx.theme.bff.rs.internal.model.UpdateIconDTO;

@Mapper(uses = OffsetDateTimeMapper.class)
public interface IconMapper {
    IconCriteria mapCriteria(IconCriteriaDTO iconCriteriaDTO);

    UpdateIcon map(UpdateIconDTO updateIconDTO);

    DeleteIconSetResponseDTO map(DeleteIconSetResponse deleteIconSetResponse);

    IconSetDTO map(IconSet iconSet);

    @Mapping(target = "removeIconsItem", ignore = true)
    IconListResponseDTO map(IconListResponse iconListResponse);

    @Mapping(target = "removeIconSetsItem", ignore = true)
    GetIconSetsResponseDTO mapIconSets(GetIconSetsResponse getIconSetsResponse);
}
