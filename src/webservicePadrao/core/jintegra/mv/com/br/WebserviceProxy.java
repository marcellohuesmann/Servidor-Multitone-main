package webservicePadrao.core.jintegra.mv.com.br;

public class WebserviceProxy implements webservicePadrao.core.jintegra.mv.com.br.Webservice {
  private String _endpoint = null;
  private webservicePadrao.core.jintegra.mv.com.br.Webservice webservice = null;
  
  public WebserviceProxy() {
    _initWebserviceProxy();
  }
  
  public WebserviceProxy(String endpoint) {
    _endpoint = endpoint;
    _initWebserviceProxy();
  }
  
  private void _initWebserviceProxy() {
    try {
      webservice = (new webservicePadrao.core.jintegra.mv.com.br.WebservicePadraoLocator()).getWebservicePadrao();
      if (webservice != null) {
        if (_endpoint != null)
          ((javax.xml.rpc.Stub)webservice)._setProperty("javax.xml.rpc.service.endpoint.address", _endpoint);
        else
          _endpoint = (String)((javax.xml.rpc.Stub)webservice)._getProperty("javax.xml.rpc.service.endpoint.address");
      }
      
    }
    catch (javax.xml.rpc.ServiceException serviceException) {}
  }
  
  public String getEndpoint() {
    return _endpoint;
  }
  
  public void setEndpoint(String endpoint) {
    _endpoint = endpoint;
    if (webservice != null)
      ((javax.xml.rpc.Stub)webservice)._setProperty("javax.xml.rpc.service.endpoint.address", _endpoint);
    
  }
  
  public webservicePadrao.core.jintegra.mv.com.br.Webservice getWebservice() {
    if (webservice == null)
      _initWebserviceProxy();
    return webservice;
  }
  
  public java.lang.String processar(java.lang.String xml) throws java.rmi.RemoteException{
    if (webservice == null)
      _initWebserviceProxy();
    return webservice.processar(xml);
  }
  
  
}