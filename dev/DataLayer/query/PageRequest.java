package DataLayer.query;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

/** Paging parameters of a list. The sort is a field name, optionally followed by ",desc". */
public record PageRequest(@Min(0) Integer page, @Min(1) @Max(200) Integer size,
                          @Pattern(regexp = "[a-zA-Z]+(,(asc|desc))?", message = "must be a field name, optionally followed by ,asc or ,desc") String sort) {
    public PageRequest {
        page = page == null ? 0 : page;
        size = size == null ? 20 : size;
    }
}
