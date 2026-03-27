package impl;

import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;

import crawler.SemanticCrawler;

public class Main {
    public static void main(String[] args) {
        // Instancia o crawler semântico
        SemanticCrawler crawler = new SemanticCrawlerImpl();

        // Cria um grafo principal para agrupar os dados coletados
        Model mainGraph = ModelFactory.createDefaultModel();

        // Define a URI inicial para a busca
        String initialResourceURI = "http://dbpedia.org/resource/Roberto_Ribeiro";

        // Executa a busca a partir da URI inicial
        System.out.println("Iniciando a busca semântica a partir de: " + initialResourceURI);
        crawler.search(mainGraph, initialResourceURI);
        System.out.println("Busca finalizada.");

        // Imprime o tamanho do grafo para conferência
        System.out.println("Total de triplas coletadas no grafo principal: " + mainGraph.size());

        //Imprimir as triplas no console em formato Turtle para ver o resultado
        System.out.println("Imprimindo o grafo em formato Turtle:");
        mainGraph.write(System.out, "TURTLE");
    }
}

