package tech.ada.tenthirty.ecommerce.services;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tech.ada.tenthirty.ecommerce.model.Compra;
import tech.ada.tenthirty.ecommerce.model.StatusCompra;
import tech.ada.tenthirty.ecommerce.repository.CompraRepository;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.assertEquals;


@ExtendWith(MockitoExtension.class)
public class ModificarStatusCompraServiceTest {

    @Mock
    CompraRepository compraRepository;

    @InjectMocks
    ModificarStatusCompraService modificarStatusCompraService;

    @Test
    public void deveAlterarOStatusCompraAoPassarPeloMetodo(){
        Compra compra =  new Compra();
        compra.setStatusCompra(StatusCompra.INICIAL);
        StatusCompra novoStatus = StatusCompra.PENDENTE;

        modificarStatusCompraService.execute(compra,novoStatus);

        assertEquals(compra.getStatusCompra(),novoStatus); //Verifica se houve alteracao
        verify(compraRepository,times(1)).save(compra);//se houve a chamada para o metodo
    }

}
