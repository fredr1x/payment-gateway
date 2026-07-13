package pp.paymentservice.mapper;

import org.mapstruct.Mapper;
import pp.paymentservice.dto.TransferResponse;
import pp.paymentservice.entities.Transfer;

@Mapper(componentModel = "spring")
public interface TransferMapper {

    public TransferResponse toTransferResponse(Transfer transfer);
}
