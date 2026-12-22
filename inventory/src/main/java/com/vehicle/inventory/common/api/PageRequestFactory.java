package com.vehicle.inventory.common.api;

import com.vehicle.inventory.common.config.PaginationProperties;
import com.vehicle.inventory.common.exception.InvalidFilterException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PageRequestFactory {

    private final PaginationProperties pagination;

    public Pageable create(Integer page, Integer size, Sort sort) {
        int pageNumber = page == null ? 0 : page;
        int pageSize = size == null ? pagination.defaultSize() : size;

        if (pageNumber < 0) {
            throw new InvalidFilterException("page must be 0 or greater");
        }
        if (pageSize < 1 || pageSize > pagination.maxSize()) {
            throw new InvalidFilterException("size must be between 1 and " + pagination.maxSize());
        }
        return PageRequest.of(pageNumber, pageSize, sort);
    }
}
