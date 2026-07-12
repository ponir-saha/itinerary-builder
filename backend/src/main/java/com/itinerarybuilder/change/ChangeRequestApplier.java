package com.itinerarybuilder.change;

public interface ChangeRequestApplier {
    boolean supports(String entityType);

    void apply(ChangeRequest request);
}
