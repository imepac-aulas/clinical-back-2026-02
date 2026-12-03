package br.edu.imepac.clinicalapi.estoque.controller;
import br.edu.imepac.clinicalapi.estoque.estoque.Unidade;
import br.edu.imepac.clinicalapi.estoque.repository.UnidadeRepository;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
@RestController @RequestMapping("/api/unidades") @RequiredArgsConstructor
public class UnidadeController {
 private final UnidadeRepository repo;
 @GetMapping public List<Unidade> listar(){return repo.findAll();}
 @GetMapping("/{id}") public Unidade buscar(@PathVariable UUID id){return repo.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));}
 @PostMapping @ResponseStatus(HttpStatus.CREATED) public Unidade criar(@jakarta.validation.Valid @RequestBody Unidade u){u.setId(null);return repo.save(u);}
 @PutMapping("/{id}") public Unidade editar(@PathVariable UUID id,@jakarta.validation.Valid @RequestBody Unidade u){buscar(id);u.setId(id);return repo.save(u);}
}
