package br.edu.imepac.clinicalapi.estoque.controller;
import br.edu.imepac.clinicalapi.estoque.estoque.Compra; import br.edu.imepac.clinicalapi.estoque.repository.CompraRepository; import org.springframework.web.bind.annotation.*; import org.springframework.http.*; import org.springframework.web.server.ResponseStatusException; import java.util.*; import lombok.RequiredArgsConstructor;
@RestController @RequiredArgsConstructor @RequestMapping("/api/compras") public class CompraController { private final CompraRepository repo; private final br.edu.imepac.clinicalapi.estoque.repository.FornecedorRepository fornecedores;
private void validar(Compra item){if(!fornecedores.existsById(item.getFornecedorId())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Fornecedor inexistente"); item.setStatus("ABERTA");}

@GetMapping public List<Compra> listar() {return repo.findAll();}
@GetMapping("/{id}") public Compra buscar(@PathVariable UUID id) {return repo.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));}
@org.springframework.transaction.annotation.Transactional @PostMapping @ResponseStatus(HttpStatus.CREATED) public Compra criar(@jakarta.validation.Valid @RequestBody Compra item) {validar(item); item.setId(null); return repo.save(item);}
@org.springframework.transaction.annotation.Transactional @PutMapping("/{id}") public Compra editar(@PathVariable UUID id,@jakarta.validation.Valid @RequestBody Compra item) {if(!"ABERTA".equals(repo.lockId(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND)).getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT,"Compra fechada"); validar(item); item.setId(id); return repo.save(item);}
}
