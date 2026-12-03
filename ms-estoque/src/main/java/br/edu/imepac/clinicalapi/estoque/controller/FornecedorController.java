package br.edu.imepac.clinicalapi.estoque.controller;
import br.edu.imepac.clinicalapi.estoque.estoque.Fornecedor; import br.edu.imepac.clinicalapi.estoque.repository.FornecedorRepository; import org.springframework.web.bind.annotation.*; import org.springframework.http.*; import org.springframework.web.server.ResponseStatusException; import java.util.*; import lombok.RequiredArgsConstructor;
@RestController @RequiredArgsConstructor @RequestMapping("/api/fornecedores") public class FornecedorController { private final FornecedorRepository repo;
@GetMapping public List<Fornecedor> listar() {return repo.findAll();}
@GetMapping("/{id}") public Fornecedor buscar(@PathVariable UUID id) {return repo.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));}
@PostMapping @ResponseStatus(HttpStatus.CREATED) public Fornecedor criar(@jakarta.validation.Valid @RequestBody Fornecedor item) {item.setId(null); return repo.save(item);}
@PutMapping("/{id}") public Fornecedor editar(@PathVariable UUID id,@jakarta.validation.Valid @RequestBody Fornecedor item) {buscar(id); item.setId(id); return repo.save(item);}
}
