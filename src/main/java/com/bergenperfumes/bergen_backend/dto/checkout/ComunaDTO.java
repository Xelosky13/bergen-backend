package com.bergenperfumes.bergen_backend.dto.checkout;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ComunaDTO {

    private Long idComuna;
    private String nombre;
    private Long idRegion;

}