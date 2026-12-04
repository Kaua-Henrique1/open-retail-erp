package com.mega.erp.modules.stock.ports.input;

import com.mega.erp.modules.stock.dto.confirm.RequisicaoConfirmacaoEntradaDTO;
import com.mega.erp.modules.stock.dto.confirm.RespostaConfirmacaoEntradaDTO;
import com.mega.erp.modules.stock.dto.preview.RespostaPreviaXmlDTO;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

public interface CasoDeUsoEntradaEstoque {

    RespostaPreviaXmlDTO processXmlPreview(MultipartFile xmlFile);

    RespostaConfirmacaoEntradaDTO confirmInbound(RequisicaoConfirmacaoEntradaDTO request, UUID userId);
}