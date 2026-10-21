package com.jmabellan.reciclab2bstats.domain;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Mirrors App\Enums\MaterialType on the Laravel side (same lowercase wire values:
 * "carton" / "plastico"), so the webhook payload needs no translation.
 */
public enum Material {
    @JsonProperty("carton")
    CARTON,
    @JsonProperty("plastico")
    PLASTICO,
}
