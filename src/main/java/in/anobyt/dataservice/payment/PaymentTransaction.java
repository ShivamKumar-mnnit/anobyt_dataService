package in.anobyt.dataservice.payment;

import in.anobyt.dataservice.common.BaseDocument;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.math.BigDecimal;

/** Every payment attempt and refund reported by the provider. Never contains card data. */
@Getter
@Setter
@Document("payment_transactions")
@CompoundIndex(def = "{'provider': 1, 'providerReference': 1, 'type': 1}", unique = true)
public class PaymentTransaction extends BaseDocument {

    @Indexed
    private String orderId;
    private String userId;
    private String provider;
    /** Payment id or refund id at the provider. */
    private String providerReference;
    private Type type;
    private ProviderPayment.Status status;
    @Field(targetType = FieldType.DECIMAL128)
    private BigDecimal amount;
    private String currency;
    private String method;
    private String failureReason;

    public enum Type {
        PAYMENT, REFUND
    }
}
