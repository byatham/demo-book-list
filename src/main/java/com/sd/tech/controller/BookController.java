package com.sd.tech.controller;

import java.util.ArrayList;
import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sd.tech.entity.Book;

@RestController
@RequestMapping("/book")
public class BookController {
	
private List<Book> listOfBooks=new ArrayList<>();

private static final List<Book> CACHE = new ArrayList<>();

	
	@PostMapping("/save")
	public Book addBook(@RequestBody Book book)
	{
		listOfBooks.add(book);
		return book;
	}
	

	@GetMapping("/all")
	public List<Book> getBooks() 
	{
		
		return listOfBooks;
	}


	@GetMapping("/{id}")
	public Book getBookById(@PathVariable int id)
	{
		
		return listOfBooks.get(id-1);
	}
	
	

    @GetMapping("/add")
    public String addBooks() {

        for (int i = 0; i < 10000; i++) {
            Book book = new Book();

            book.setId(i);
            book.setName("Book-" + i);

            CACHE.add(book);
        }

        return "Books added";
    }


}
