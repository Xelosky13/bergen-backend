package com.bergenperfumes.bergen_backend.dto.checkout;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
public class CrearDireccionDTO {

    @NotNull(message = "La comuna es obligatoria")
    @Min(value = 1, message = "La comuna no es válida")
    private Long idComuna;

    @Size(max = 50, message = "El alias no puede superar los 50 caracteres")
    private String alias;

    @NotBlank(message = "La calle es obligatoria")
    @Size(max = 150, message = "La calle no puede superar los 150 caracteres")
    private String calle;

    @NotBlank(message = "El número es obligatorio")
    @Size(max = 20, message = "El número no puede superar los 20 caracteres")
    private String numero;

    @Size(max = 50, message = "El departamento no puede superar los 50 caracteres")
    private String departamento;

    @Size(max = 255, message = "La referencia no puede superar los 255 caracteres")
    private String referencia;

    @Size(max = 15, message = "El código postal no puede superar los 15 caracteres")
    private String codigoPostal;

}