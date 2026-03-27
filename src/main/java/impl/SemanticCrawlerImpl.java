package impl;
import java.nio.charset.Charset;
import java.nio.charset.CharsetEncoder; 
import java.util.HashSet;

import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.rdf.model.RDFNode;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.rdf.model.Statement;
import org.apache.jena.rdf.model.StmtIterator;
import org.apache.jena.vocabulary.OWL;

import crawler.SemanticCrawler;//predicado

public class SemanticCrawlerImpl implements SemanticCrawler {

    // Conjunto para evitar loops infinitos, garantindo que cada URI seja visitada uma única vez
    private final HashSet<String> urisVisitadas = new HashSet<>();
    
    // Filtro exigido pelo "Leiame.pdf" para processar apenas caracteres latinos
    private final CharsetEncoder encoder = Charset.forName("ISO-8859-1").newEncoder();

    @Override
    public void search(Model graph, String resourceURI) {
        // Validação 1: Ignora se a URI já foi processada (evita recursão infinita)
        if (urisVisitadas.contains(resourceURI)) {
            return;
        }

        // Validação 2: Ignora se a URI contiver caracteres fora do alfabeto latino[cite: 95, 97].
        if (!encoder.canEncode(resourceURI)) {
            return;
        }

        System.out.println("[Deferenciando] -> " + resourceURI);

        // Passo 1: Marcar como visitada e dereferenciar o recurso (baixar o RDF)
        urisVisitadas.add(resourceURI);
        //
        Model tempModel = ModelFactory.createDefaultModel();
        
        try {
            // Tenta carregar os dados da Web para o modelo temporário[cite: 54, 60].
            tempModel.read(resourceURI);
            
            // Passo 2: Coletar todos os fatos (triplas) onde o recurso é o sujeito[cite: 55, 61].
            coletarFatos(graph, tempModel, resourceURI);
            
            // Passo 3: Navegar por links owl:sameAs (Busca em Profundidade)[cite: 40, 50, 57].
            navegarSameAs(graph, tempModel, resourceURI);
            
        } catch (Exception e) {
            // Se houver erro de rede ou formato no read(), apenas ignora e continua o crawler[cite: 86].
            System.err.println("Erro ao acessar: " + resourceURI);
        }
    }

    /**
     * Coleta triplas sobre o recurso. Se o objeto for um Blank Node, explora-o[cite: 73, 75].
     */
    private void coletarFatos(Model mainGraph, Model tempModel, String resourceURI) {
        Resource resource = tempModel.createResource(resourceURI);
        // Lista todas as triplas: <resourceURI> <propriedade> <objeto>[cite: 56, 61].
        StmtIterator it = tempModel.listStatements(resource, null, (RDFNode) null);
        
        while (it.hasNext()) {
            Statement stmt = it.nextStatement();
            mainGraph.add(stmt); // Adiciona a tripla ao grafo de integração[cite: 51, 86].
            
            // Regra especial: se o objeto for um nó em branco, deve-se coletar seus dados[cite: 73, 74].
            if (stmt.getObject().isAnon()) {
                explorarBlankNode(mainGraph, stmt.getObject().asResource(), tempModel);
            }
        }
    }

    /**
     * Navega pelos links owl:sameAs em ambas as direções (sujeito e objeto)[cite: 58, 59, 64].
     */
    private void navegarSameAs(Model mainGraph, Model tempModel, String resourceURI) {
        Resource resource = tempModel.createResource(resourceURI);
        
        // Direção 1: <URI> owl:sameAs <Objeto>[cite: 58, 65].
        StmtIterator dir = tempModel.listStatements(resource, OWL.sameAs, (RDFNode) null);
        while (dir.hasNext()) {
            processarLink(mainGraph, dir.nextStatement().getObject(), tempModel);
        }
        
        // Direção 2: <Sujeito> owl:sameAs <URI>[cite: 59, 65].
        StmtIterator rev = tempModel.listStatements(null, OWL.sameAs, resource);
        while (rev.hasNext()) {
            processarLink(mainGraph, rev.nextStatement().getSubject(), tempModel);
        }
    }

    /**
     * Decide se deve fazer uma nova busca na web (URI) ou explorar localmente (Blank Node)[cite: 66, 76].
     */
    private void processarLink(Model mainGraph, RDFNode node, Model tempModel) {
        if (node.isResource()) {
            if (node.isAnon()) {
                // Se o link for um Blank Node, coleta os fatos dele sem dar 'read'[cite: 75, 76].
                explorarBlankNode(mainGraph, node.asResource(), tempModel);
            } else {
                // Se for uma URI, chama search() recursivamente (Busca em Profundidade)[cite: 50, 67].
                search(mainGraph, node.asResource().getURI());
            }
        }
    }

    /**
     * Explora recursivamente as propriedades de um Blank Node dentro do modelo já baixado.
     */
    private void explorarBlankNode(Model mainGraph, Resource bnode, Model tempModel) {
        // Busca triplas onde o Blank Node é o sujeito[cite: 73, 74].
        StmtIterator it = tempModel.listStatements(bnode, null, (RDFNode) null);
        while (it.hasNext()) {
            Statement stmt = it.nextStatement();
            mainGraph.add(stmt);
            
            // Se encontrar outro Blank Node internamente, continua a recursão[cite: 74].
            if (stmt.getObject().isAnon()) {
                explorarBlankNode(mainGraph, stmt.getObject().asResource(), tempModel);
            }
        }
    }
}


