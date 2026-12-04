package com.mega.erp.modules.stock.adapters;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.mega.erp.modules.stock.dto.NfeXmlDTO;
import com.mega.erp.modules.stock.dto.ProdutoNfeXmlDTO;
import com.mega.erp.modules.stock.exception.XmlInvalidoException;
import com.mega.erp.modules.stock.ports.input.PortaLeituraXmlNfe;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Component
public class AdaptadorLeituraXmlJackson implements PortaLeituraXmlNfe {

    private final XmlMapper xmlMapper;

    public AdaptadorLeituraXmlJackson() {
        this.xmlMapper = new XmlMapper();
        this.xmlMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    @Override
    public NfeXmlDTO parseXml(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new XmlInvalidoException("O arquivo XML da NF-e é obrigatório e não pode estar vazio");
        }

        try {
            NfeXmlDTO nfe = xmlMapper.readValue(file.getInputStream(), NfeXmlDTO.class);
            normalize(nfe);
            if (nfe.getProdutos().isEmpty()) {
                throw new XmlInvalidoException("O XML da NF-e não contém nenhum item de produto");
            }
            return nfe;
        } catch (XmlInvalidoException e) {
            throw e;
        } catch (IOException e) {
            throw new XmlInvalidoException("O XML da NF-e é inválido ou está malformado", e);
        }
    }

    private void normalize(NfeXmlDTO nfe) {
        if (nfe == null) {
            return;
        }

        String protocolKey = null;
        if (nfe.getProtNfe() != null
                && nfe.getProtNfe().getInfProt() != null) {
            protocolKey = nfe.getProtNfe().getInfProt().getChNFe();
        }

        NfeXmlDTO.InfNfeDTO infNFe = null;
        if (nfe.getNfe() != null) {
            infNFe = nfe.getNfe().getInfNFe();
        }

        String infNfeId = infNFe == null ? null : infNFe.getId();
        if (infNfeId != null) {
            infNfeId = infNfeId.replaceFirst("^NFe", "");
        }

        nfe.setChaveAcesso(protocolKey != null && !protocolKey.isBlank()
                ? protocolKey
                : infNfeId);

        if (infNFe != null && infNFe.getEmitente() != null) {
            nfe.setCnpjEmitente(infNFe.getEmitente().getCnpj());
            nfe.setNomeEmitente(infNFe.getEmitente().getNome());
        }

        List<ProdutoNfeXmlDTO> produtos = new ArrayList<>();
        if (infNFe != null && infNFe.getDetalhes() != null) {
            for (NfeXmlDTO.DetDTO detalhe : infNFe.getDetalhes()) {
                if (detalhe != null && detalhe.getProd() != null) {
                    produtos.add(detalhe.getProd());
                }
            }
        }
        nfe.setProdutos(produtos);
    }
}