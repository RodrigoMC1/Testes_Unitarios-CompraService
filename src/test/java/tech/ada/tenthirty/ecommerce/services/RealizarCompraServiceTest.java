package tech.ada.tenthirty.ecommerce.services;

import io.swagger.v3.oas.annotations.extensions.Extension;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tech.ada.tenthirty.ecommerce.exception.NotFoundException;
import tech.ada.tenthirty.ecommerce.model.Compra;
import tech.ada.tenthirty.ecommerce.model.Item;
import tech.ada.tenthirty.ecommerce.model.StatusCompra;
import tech.ada.tenthirty.ecommerce.payload.CompraRequest;
import tech.ada.tenthirty.ecommerce.payload.ItemAdicionadoRequest;
import tech.ada.tenthirty.ecommerce.payload.response.CompraResponse;
import tech.ada.tenthirty.ecommerce.queue.ReservarItemEstoqueProducer;
import tech.ada.tenthirty.ecommerce.queue.payload.ReservarEstoqueRequest;
import tech.ada.tenthirty.ecommerce.repository.CompraRepository;
import tech.ada.tenthirty.ecommerce.repository.ItemRepository;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class RealizarCompraServiceTest {

    @Mock
    ItemRepository itemRepository;

    @Mock
    NotificarClienteService notificarClienteService;

    @Mock
    ReservarItemEstoqueProducer reservarItemEstoqueProducer;

    @Mock
    CompraRepository compraRepository;

    @Mock
    ModificarStatusCompraService modificarStatusCompraService;

    @InjectMocks
    RealizarCompraService realizarCompraService;

    @Test
    public void deveRealizarCompra(){
        //que chegou por parametro
        String idRequest = "1a";
        CompraRequest compraRequest = new CompraRequest();
        compraRequest.setCompraId(idRequest);

        //busca retorna esta compra
        Compra compra = new Compra();
        long idCompra = 1;
        compra.setId(idCompra);
        compra.setIdentificador(compraRequest.getCompraId());

        Item item = new Item();
        item.setQuantidadeUnidade(1);
        item.setValorUnitario(BigDecimal.valueOf(100));
        List<Item> items = Arrays.asList(item);

        when(compraRepository.findByIdentificador(compraRequest.getCompraId())).thenReturn(Optional.of(compra));
        when(itemRepository.findByCompraId(compra.getId())).thenReturn(items);

        //Executar
        CompraResponse resposta = realizarCompraService.realizarCompra(compraRequest);

        // VERIFICAR
        assertNotNull(resposta);
        assertEquals(idRequest, resposta.getId());
        assertEquals(1, resposta.getItens().size());

        verify(modificarStatusCompraService).execute(compra, StatusCompra.PENDENTE);
        verify(notificarClienteService).enviarConfirmacaoCompraCliente("1a");

    }

    @Test
    public void deveRetornarErroQuandoCompraNaoExiste(){
        //que chegou por parametro
        String idRequest = "1a";
        CompraRequest compraRequest = new CompraRequest();
        compraRequest.setCompraId(idRequest);

        when(compraRepository.findByIdentificador(compraRequest.getCompraId())).thenReturn(Optional.empty());

        //ira lancar um NotFoundException
        assertThrows(NotFoundException.class, () -> realizarCompraService.realizarCompra(compraRequest));

        verifyNoInteractions(notificarClienteService, modificarStatusCompraService);//garante que nao chamou os metodos
    }

    @Test
    public void deveVerificarSeOsDadosEnviadosParaReservarItemsEstaoCorretos(){
        //que chegou por parametro
        String idRequest = "1a";
        CompraRequest compraRequest = new CompraRequest();
        compraRequest.setCompraId(idRequest);

        //busca retorna esta compra
        Compra compra = new Compra();
        long idCompra = 1;
        compra.setId(idCompra);
        compra.setIdentificador(compraRequest.getCompraId());

        Item item = new Item();
        item.setQuantidadeUnidade(1);
        item.setValorUnitario(BigDecimal.valueOf(100));
        List<Item> items = Arrays.asList(item);

        when(compraRepository.findByIdentificador(compraRequest.getCompraId())).thenReturn(Optional.of(compra));
        when(itemRepository.findByCompraId(compra.getId())).thenReturn(items);

        //Executar
        CompraResponse resposta = realizarCompraService.realizarCompra(compraRequest);

        // Captura o objeto que foi enviado para o Producer
        ArgumentCaptor<ReservarEstoqueRequest> captor = ArgumentCaptor.forClass(ReservarEstoqueRequest.class);

        verify(reservarItemEstoqueProducer).publish(captor.capture());

        // VERIFICAR
        // Valida se o conteúdo do objeto enviado está correto
        ReservarEstoqueRequest enviado = captor.getValue();
        assertEquals(idRequest, enviado.getCompraId());
        assertEquals(1, enviado.getItems().size());
    }

    @Test
    public void deveVerificarSeOsDadosDomapToItemAdicionadoRequestEstaoCorretos(){
        //que chegou por parametro
        String idRequest = "1a";
        CompraRequest compraRequest = new CompraRequest();
        compraRequest.setCompraId(idRequest);

        //busca retorna esta compra
        Compra compra = new Compra();
        long idCompra = 1;
        compra.setId(idCompra);
        compra.setIdentificador(compraRequest.getCompraId());

        Item item = new Item();
        item.setQuantidadeUnidade(5);
        item.setSku("SKU-123");
        item.setValorUnitario(new BigDecimal("49.90"));
        List<Item> items = Arrays.asList(item);

        when(compraRepository.findByIdentificador(compraRequest.getCompraId())).thenReturn(Optional.of(compra));
        when(itemRepository.findByCompraId(compra.getId())).thenReturn(items);

        //Executar
        CompraResponse resposta = realizarCompraService.realizarCompra(compraRequest);

        // Capturar o item adicionado
        ItemAdicionadoRequest itemAdicionadoRequest = resposta.getItens().get(0);

        assertEquals(5, itemAdicionadoRequest.getQuantidade());
        assertEquals("SKU-123", itemAdicionadoRequest.getSkuId());
        assertEquals(49.90, itemAdicionadoRequest.getValorUnitario(),0.001);//Terceiro parametro margem de erro 49,90 = 49,9

    }

}
