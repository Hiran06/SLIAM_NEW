import z from 'zod/v4';

export const customerMapValidation = z.object({
  id: z.string().optional(),
  assetClass: z
    .string()
    .min(1, { message: 'Asset class should have at least one character' })
    .max(4, {
      message: 'Asset class should not exceed 4 characters.',
    }),
  productId: z
    .string()
    .refine(
      (val) => {
        // Allow empty values
        if (val.trim() === '') {
          return true;
        }
        // Check minimum length constraint
        return val.length >= 5;
      },
      {
        message: 'Product ID should have at least 5 characters.',
      }
    )
    .refine(
      (val) => {
        // Allow empty values
        if (val.trim() === '') {
          return true;
        }
        // Check maximum length constraint
        return val.length <= 15;
      },
      {
        message: 'Product ID should not exceed 15 characters.',
      }
    ),
  serviceId: z.object({
    serviceNbr: z
      .string()
      // .nonempty({ message: 'Service ID should have at least 5 characters.' })
      .min(5, { message: 'Service ID should have at least 5 characters' })
      .max(15, {
        message: 'Service ID should not exceed 15 characters.',
      }),
  }),
  annualRate: z
    .string()
    /* .nonempty({ message: 'Annual Rate should be zero or greater.' }) */
    .refine(
      (val) => {
        // Check if not empty and is a valid positive number format
        return (
          val.trim() !== '' &&
          !/[eE]/.test(val) &&
          !/^-/.test(val) &&
          (val === '0' || !/^0\d/.test(val)) &&
          /^(0|[1-9]\d*)(\.\d+)?$/.test(val)
        );
      },
      {
        message: 'Annual Rate should be zero or greater.',
      }
    )
    .transform((val) => Number(val)),
  coverage: z
    .string()
    .min(1, {
      message: 'Coverage Code should have at least one character.',
    })
    .max(15, {
      message: 'Coverage Code should not exceed 15 characters.',
    }),
  customerNbr: z
    .string()
    .min(2, {
      message: 'Customer Nbr should have at least 2 characters',
    })
    .max(15, {
      message: 'Customer Nbr should not exceed 15 characters.',
    }),
  quoteNbr: z
    .string()
    .min(1, {
      message: 'Quote Nbr should have at least one character',
    })
    .max(15, {
      message: 'Quote Nbr should not exceed 16 characters.',
    }),
});
