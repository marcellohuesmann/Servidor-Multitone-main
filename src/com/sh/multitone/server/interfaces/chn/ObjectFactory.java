
package com.sh.multitone.server.interfaces.chn;

import javax.xml.bind.JAXBElement;
import javax.xml.bind.annotation.XmlElementDecl;
import javax.xml.bind.annotation.XmlRegistry;
import javax.xml.namespace.QName;


/**
 * This object contains factory methods for each 
 * Java content interface and Java element interface 
 * generated in the com.sh.multitone.server.interfaces.chn package. 
 * <p>An ObjectFactory allows you to programatically 
 * construct new instances of the Java representation 
 * for XML content. The Java representation of XML 
 * content can consist of schema derived interfaces 
 * and classes representing the binding of schema 
 * type definitions, element declarations and model 
 * groups.  Factory methods for each of these are 
 * provided in this class.
 * 
 */
@XmlRegistry
public class ObjectFactory {

    private final static QName _ImportacaoResponse_QNAME = new QName("http://mt.br/", "importacaoResponse");
    private final static QName _Importacao_QNAME = new QName("http://mt.br/", "importacao");

    /**
     * Create a new ObjectFactory that can be used to create new instances of schema derived classes for package: com.sh.multitone.server.interfaces.chn
     * 
     */
    public ObjectFactory() {
    }

    /**
     * Create an instance of {@link ImportacaoResponse }
     * 
     */
    public ImportacaoResponse createImportacaoResponse() {
        return new ImportacaoResponse();
    }

    /**
     * Create an instance of {@link Importacao }
     * 
     */
    public Importacao createImportacao() {
        return new Importacao();
    }

    /**
     * Create an instance of {@link JAXBElement }{@code <}{@link ImportacaoResponse }{@code >}}
     * 
     */
    @XmlElementDecl(namespace = "http://mt.br/", name = "importacaoResponse")
    public JAXBElement<ImportacaoResponse> createImportacaoResponse(ImportacaoResponse value) {
        return new JAXBElement<ImportacaoResponse>(_ImportacaoResponse_QNAME, ImportacaoResponse.class, null, value);
    }

    /**
     * Create an instance of {@link JAXBElement }{@code <}{@link Importacao }{@code >}}
     * 
     */
    @XmlElementDecl(namespace = "http://mt.br/", name = "importacao")
    public JAXBElement<Importacao> createImportacao(Importacao value) {
        return new JAXBElement<Importacao>(_Importacao_QNAME, Importacao.class, null, value);
    }

}
