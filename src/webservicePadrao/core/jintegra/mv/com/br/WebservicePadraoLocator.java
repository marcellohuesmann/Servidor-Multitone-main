/**
 * WebservicePadraoLocator.java
 *
 * This file was auto-generated from WSDL
 * by the Apache Axis 1.4 Apr 22, 2006 (06:55:48 PDT) WSDL2Java emitter.
 */

package webservicePadrao.core.jintegra.mv.com.br;

public class WebservicePadraoLocator extends org.apache.axis.client.Service implements webservicePadrao.core.jintegra.mv.com.br.WebservicePadrao {

	private static final long serialVersionUID = 1L;

	public WebservicePadraoLocator() {
    }


    public WebservicePadraoLocator(org.apache.axis.EngineConfiguration config) {
        super(config);
    }

    public WebservicePadraoLocator(java.lang.String wsdlLoc, javax.xml.namespace.QName sName) throws javax.xml.rpc.ServiceException {
        super(wsdlLoc, sName);
    }

    // Use to get a proxy class for WebservicePadrao
    private java.lang.String WebservicePadrao_address = "http://srv-integra2-vm:8084/jintegra_core/services/WebservicePadrao";

    public java.lang.String getWebservicePadraoAddress() {
        return WebservicePadrao_address;
    }

    // The WSDD service name defaults to the port name.
    private java.lang.String WebservicePadraoWSDDServiceName = "WebservicePadrao";

    public java.lang.String getWebservicePadraoWSDDServiceName() {
        return WebservicePadraoWSDDServiceName;
    }

    public void setWebservicePadraoWSDDServiceName(java.lang.String name) {
        WebservicePadraoWSDDServiceName = name;
    }

    public webservicePadrao.core.jintegra.mv.com.br.Webservice getWebservicePadrao() throws javax.xml.rpc.ServiceException {
       java.net.URL endpoint;
        try {
            endpoint = new java.net.URL(WebservicePadrao_address);
        }
        catch (java.net.MalformedURLException e) {
            throw new javax.xml.rpc.ServiceException(e);
        }
        return getWebservicePadrao(endpoint);
    }

    public webservicePadrao.core.jintegra.mv.com.br.Webservice getWebservicePadrao(java.net.URL portAddress) throws javax.xml.rpc.ServiceException {
        try {
            webservicePadrao.core.jintegra.mv.com.br.WebservicePadraoSoapBindingStub _stub = new webservicePadrao.core.jintegra.mv.com.br.WebservicePadraoSoapBindingStub(portAddress, this);
            _stub.setPortName(getWebservicePadraoWSDDServiceName());
            return _stub;
        }
        catch (org.apache.axis.AxisFault e) {
            return null;
        }
    }

    public void setWebservicePadraoEndpointAddress(java.lang.String address) {
        WebservicePadrao_address = address;
    }

    /**
     * For the given interface, get the stub implementation.
     * If this service has no port for the given interface,
     * then ServiceException is thrown.
     */
    @SuppressWarnings("rawtypes")
	public java.rmi.Remote getPort(Class serviceEndpointInterface) throws javax.xml.rpc.ServiceException {
        try {
            if (webservicePadrao.core.jintegra.mv.com.br.Webservice.class.isAssignableFrom(serviceEndpointInterface)) {
                webservicePadrao.core.jintegra.mv.com.br.WebservicePadraoSoapBindingStub _stub = new webservicePadrao.core.jintegra.mv.com.br.WebservicePadraoSoapBindingStub(new java.net.URL(WebservicePadrao_address), this);
                _stub.setPortName(getWebservicePadraoWSDDServiceName());
                return _stub;
            }
        }
        catch (java.lang.Throwable t) {
            throw new javax.xml.rpc.ServiceException(t);
        }
        throw new javax.xml.rpc.ServiceException("There is no stub implementation for the interface:  " + (serviceEndpointInterface == null ? "null" : serviceEndpointInterface.getName()));
    }

    /**
     * For the given interface, get the stub implementation.
     * If this service has no port for the given interface,
     * then ServiceException is thrown.
     */
    @SuppressWarnings("rawtypes")
	public java.rmi.Remote getPort(javax.xml.namespace.QName portName, Class serviceEndpointInterface) throws javax.xml.rpc.ServiceException {
        if (portName == null) {
            return getPort(serviceEndpointInterface);
        }
        java.lang.String inputPortName = portName.getLocalPart();
        if ("WebservicePadrao".equals(inputPortName)) {
            return getWebservicePadrao();
        }
        else  {
            java.rmi.Remote _stub = getPort(serviceEndpointInterface);
            ((org.apache.axis.client.Stub) _stub).setPortName(portName);
            return _stub;
        }
    }

    public javax.xml.namespace.QName getServiceName() {
        return new javax.xml.namespace.QName("http://br.com.mv.jintegra.core.webservicePadrao", "WebservicePadrao");
    }

    @SuppressWarnings("rawtypes")
	private java.util.HashSet ports = null;

    @SuppressWarnings({ "rawtypes", "unchecked" })
	public java.util.Iterator getPorts() {
        if (ports == null) {
            ports = new java.util.HashSet();
            ports.add(new javax.xml.namespace.QName("http://br.com.mv.jintegra.core.webservicePadrao", "WebservicePadrao"));
        }
        return ports.iterator();
    }

    /**
    * Set the endpoint address for the specified port name.
    */
    public void setEndpointAddress(java.lang.String portName, java.lang.String address) throws javax.xml.rpc.ServiceException {
        
if ("WebservicePadrao".equals(portName)) {
            setWebservicePadraoEndpointAddress(address);
        }
        else 
{ // Unknown Port Name
            throw new javax.xml.rpc.ServiceException(" Cannot set Endpoint Address for Unknown Port" + portName);
        }
    }

    /**
    * Set the endpoint address for the specified port name.
    */
    public void setEndpointAddress(javax.xml.namespace.QName portName, java.lang.String address) throws javax.xml.rpc.ServiceException {
        setEndpointAddress(portName.getLocalPart(), address);
    }

}
