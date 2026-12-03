package br.edu.imepac.clinicalapi.estoque.controller;
import br.edu.imepac.clinicalapi.estoque.estoque.UnidadeMedida; import br.edu.imepac.clinicalapi.estoque.repository.UnidadeMedidaRepository; import org.springframework.web.bind.annotation.*; import org.springframework.http.*; import org.springframework.web.server.ResponseStatusException; import java.util.*; import lombok.RequiredArgsConstructor;
@RestController @RequiredArgsConstructor @RequestMapping("/api/unidades-medida") public class UnidadeMedidaController { private final UnidadeMedidaRepository repo;
@GetMapping public List<UnidadeMedida> listar() {return repo.findAll();}
@GetMapping("/{id}") public UnidadeMedida buscar(@PathVariable UUID id) {return repo.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));}
@PostMapping @ResponseStatus(HttpStatus.CREATED) public UnidadeMedida criar(@jakarta.validation.Valid @RequestBody UnidadeMedida item) {item.setId(null); return repo.save(item);}
@PutMapping("/{id}") public UnidadeMedida editar(@PathVariable UUID id,@jakarta.validation.Valid @RequestBody UnidadeMedida item) {buscar(id); item.setId(id); return repo.save(item);}
}
