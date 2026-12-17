package ma.digitalhub.payment;

import ma.digitalhub.shared.error.NotFoundException;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;

/**
 * Registry of configured providers — checkout code resolves a provider by id
 * without knowing any SDK. Adding/switching a provider = adding a bean.
 */
@Component
public class PaymentProviderRegistry {

    private final Map<PaymentProviderId, PaymentProvider> providers =
            new EnumMap<>(PaymentProviderId.class);

    public PaymentProviderRegistry(Collection<PaymentProvider> discovered) {
        discovered.forEach(provider -> providers.put(provider.id(), provider));
    }

    public PaymentProvider byId(PaymentProviderId id) {
        PaymentProvider provider = providers.get(id);
        if (provider == null) {
            throw new NotFoundException("PROVIDER_NOT_CONFIGURED",
                    "Payment provider " + id + " is not configured in this environment");
        }
        return provider;
    }

    public boolean isAvailable(PaymentProviderId id) {
        return providers.containsKey(id);
    }
}
