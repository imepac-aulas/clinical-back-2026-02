package br.edu.imepac.clinicalapi.estoque.controller;
import br.edu.imepac.clinicalapi.estoque.estoque.LocalEstoque; import br.edu.imepac.clinicalapi.estoque.repository.LocalEstoqueRepository; import org.springframework.web.bind.annotation.*; import org.springframework.http.*; import org.springframework.web.server.ResponseStatusException; import java.util.*; import lombok.RequiredArgsConstructor;
@RestController @RequiredArgsConstructor @RequestMapping("/api/locais-estoque") public class LocalEstoqueController { private final LocalEstoqueRepository repo; private final br.edu.imepac.clinicalapi.estoque.repository.UnidadeRepository unidades;
private void validar(LocalEstoque item){if(item.getUnidadeId()!=null && !unidades.existsById(item.getUnidadeId())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Unidade inexistente");}
@GetMapping public List<LocalEstoque> listar() {return repo.findAll();}
@GetMapping("/{id}") public LocalEstoque buscar(@PathVariable UUID id) {return repo.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));}
@PostMapping @ResponseStatus(HttpStatus.CREATED) public LocalEstoque criar(@jakarta.validation.Valid @RequestBody LocalEstoque item) {validar(item); item.setId(null); return repo.save(item);}
@PutMapping("/{id}") public LocalEstoque editar(@PathVariable UUID id,@jakarta.validation.Valid @RequestBody LocalEstoque item) {buscar(id); validar(item); item.setId(id); return repo.save(item);}
}
