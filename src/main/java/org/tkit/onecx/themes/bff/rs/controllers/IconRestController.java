package org.tkit.onecx.themes.bff.rs.controllers;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.core.Response;

import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.resteasy.reactive.ClientWebApplicationException;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;
import org.tkit.onecx.themes.bff.rs.mappers.ExceptionMapper;
import org.tkit.onecx.themes.bff.rs.mappers.IconMapper;
import org.tkit.quarkus.log.cdi.LogService;

import gen.org.tkit.onecx.theme.bff.clients.api.IconsInternalApi;
import gen.org.tkit.onecx.theme.bff.clients.model.DeleteIconSetResponse;
import gen.org.tkit.onecx.theme.bff.clients.model.GetIconSetsResponse;
import gen.org.tkit.onecx.theme.bff.clients.model.IconListResponse;
import gen.org.tkit.onecx.theme.bff.clients.model.IconSet;
import gen.org.tkit.onecx.theme.bff.clients.model.ImportIconSetRequest;
import gen.org.tkit.onecx.theme.bff.rs.internal.IconsInternalApiService;
import gen.org.tkit.onecx.theme.bff.rs.internal.model.IconCriteriaDTO;
import gen.org.tkit.onecx.theme.bff.rs.internal.model.ImportIconSetRequestDTO;
import gen.org.tkit.onecx.theme.bff.rs.internal.model.UpdateIconDTO;

@ApplicationScoped
@Transactional(value = Transactional.TxType.NOT_SUPPORTED)
@LogService
public class IconRestController implements IconsInternalApiService {

    @Inject
    @RestClient
    IconsInternalApi iconsApi;

    @Inject
    IconMapper iconMapper;

    @Inject
    ExceptionMapper exceptionMapper;

    @Override
    public Response deleteIconSetByRefIdAndPrefix(String refId, String prefix) {
        try (Response response = iconsApi.deleteIconSetByRefIdAndPrefix(refId, prefix)) {
            // the iconset is not deleted if it contains locked icons
            if (response.getStatus() == Response.Status.OK.getStatusCode()) {
                var result = iconMapper.map(response.readEntity(DeleteIconSetResponse.class));
                return Response.ok(result).build();
            }
            return Response.status(response.getStatus()).build();
        }
    }

    @Override
    public Response findIconSetsByRefId(String refId) {
        try (Response response = iconsApi.findIconSetsByRefId(refId)) {
            var mappedIconSetList = iconMapper.mapIconSets(response.readEntity(GetIconSetsResponse.class));
            return Response.status(response.getStatus()).entity(mappedIconSetList).build();
        }
    }

    @Override
    public Response findIconsByCriteria(String refId, IconCriteriaDTO iconCriteriaDTO) {
        try (Response response = iconsApi.findIconsByCriteria(refId, iconMapper.mapCriteria(iconCriteriaDTO))) {

            var mappedIconList = iconMapper.map(response.readEntity(IconListResponse.class));
            return Response.status(response.getStatus()).entity(mappedIconList).build();
        }
    }

    @Override
    public Response importIconSetByUrl(String refId, ImportIconSetRequestDTO importIconSetRequestDTO) {
        try (Response response = iconsApi.importIconSetByUrl(refId, new ImportIconSetRequest()
                .url(importIconSetRequestDTO.getUrl()))) {
            if (response.getStatus() == Response.Status.OK.getStatusCode()) {
                var iconSet = iconMapper.map(response.readEntity(IconSet.class));
                return Response.ok(iconSet).build();
            }
            return Response.status(response.getStatus()).build();
        }
    }

    @Override
    public Response uploadIconSet(String refId, byte[] body) {
        try (Response response = iconsApi.uploadIconSet(refId, body)) {
            return Response.status(response.getStatus()).build();
        }
    }

    @Override
    public Response updateIcon(String refId, String id, UpdateIconDTO updateIconDTO) {
        try (Response response = iconsApi.updateIcon(refId, id, iconMapper.map(updateIconDTO))) {
            return Response.status(response.getStatus()).build();
        }
    }

    @Override
    public Response deleteIcon(String refId, String id) {
        try (Response response = iconsApi.deleteIcon(refId, id)) {
            return Response.status(response.getStatus()).build();
        }
    }

    @ServerExceptionMapper
    public Response restException(ClientWebApplicationException ex) {
        return exceptionMapper.clientException(ex);
    }
}
